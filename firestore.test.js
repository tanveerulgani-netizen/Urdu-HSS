const test = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DATABASE_ID = 'ai-studio-android-scholarl-4f8a51f3-706f-4871-b97f-a05d906ed53e';
const RULES = fs.readFileSync('firestore.rules', 'utf8');

const PRIMARY_ADMIN_UID = 'RUxxeqT9NmOzUdRJTvzuwtAeTPC2';
const TEACHER_ADMIN_UID = 'teacher-tanveerulgani-uid';
const USERS_ADMIN_UID = 'users-admin-uid-2';
const ADMINS_MARKER_UID = 'admins-marker-uid-3';
const VIEWER_UID = 'viewer-uid-4';
const OLD_ADMIN_ID_UID = 'old-ca7496-uid-5';

function validCoursePayload(uid) {
  return {
    name: 'Urdu Literature',
    code: 'URDU 101',
    teacher: 'Mr. Rashid Mahmood',
    room: 'Hall A-1',
    credits: 4,
    targetGrade: 92,
    colorHex: 0xFF1A365D,
    createdBy: uid,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  };
}

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      databaseId: DATABASE_ID,
    },
  });
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${USERS_ADMIN_UID}`).set({ role: 'admin' });
    await db.doc(`users/${VIEWER_UID}`).set({ role: 'viewer' });
    await db.doc(`admins/${ADMINS_MARKER_UID}`).set({ role: 'admin' });
    await db.doc('courses/course-1').set(validCoursePayload(PRIMARY_ADMIN_UID));
  });
});

test.after(async () => {
  await testEnv.cleanup();
});

test('unauthenticated users cannot read or write any collection', async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.doc('courses/course-1').get());
  await assertFails(db.collection('courses').get());
  await assertFails(db.doc(`users/${USERS_ADMIN_UID}`).get());
  await assertFails(db.doc(`admins/${ADMINS_MARKER_UID}`).get());
  await assertFails(db.doc('courses/course-2').set(validCoursePayload('anon')));
});

test('tanveerulgani@urduhss.local (case-insensitive) and its UID have full Admin access', async () => {
  const byEmailUpper = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'TanveerUlGani@urduhss.local',
  }).firestore();
  const byEmailLower = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();
  const byUid = testEnv.authenticatedContext(PRIMARY_ADMIN_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(byEmailUpper.doc('courses/course-upper').set(validCoursePayload(TEACHER_ADMIN_UID)));
  await assertSucceeds(
    byEmailLower.doc('courses/course-upper').update({
      name: 'Urdu Literature II',
      updatedAt: now,
    })
  );
  await assertSucceeds(byUid.doc('courses/course-upper').delete());
});

test('other teacher IDs including former CA7496 remain strictly read-only', async () => {
  const otherTeacherDb = testEnv.authenticatedContext(VIEWER_UID, {
    email: 'ab1234@urduhss.local',
  }).firestore();
  const oldAdminIdDb = testEnv.authenticatedContext(OLD_ADMIN_ID_UID, {
    email: 'ca7496@urduhss.local',
  }).firestore();

  await assertSucceeds(otherTeacherDb.collection('courses').get());
  await assertSucceeds(oldAdminIdDb.collection('courses').get());

  await assertFails(otherTeacherDb.doc('courses/course-2').set(validCoursePayload(VIEWER_UID)));
  await assertFails(oldAdminIdDb.doc('courses/course-3').set(validCoursePayload(OLD_ADMIN_ID_UID)));
  await assertFails(otherTeacherDb.doc('courses/course-1').delete());
});

test('users/{uid} role == admin (case-insensitive) and admins/{uid} marker grant write access without email claim', async () => {
  const usersAdminDb = testEnv.authenticatedContext(USERS_ADMIN_UID).firestore();
  const markerAdminDb = testEnv.authenticatedContext(ADMINS_MARKER_UID).firestore();

  await assertSucceeds(usersAdminDb.doc('courses/course-u').set(validCoursePayload(USERS_ADMIN_UID)));
  await assertSucceeds(markerAdminDb.doc('courses/course-m').set(validCoursePayload(ADMINS_MARKER_UID)));

  // Mixed-case / uppercase role and missing role or non-string role with admins/{uid} fallback
  const mixedRoleUid = 'mixed-role-admin-uid';
  const upperRoleUid = 'upper-role-admin-uid';
  const missingRoleMarkerUid = 'missing-role-marker-uid';
  const nonStringRoleViewerUid = 'non-string-role-viewer-uid';
  const missingRoleViewerUid = 'missing-role-viewer-uid';

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${mixedRoleUid}`).set({ role: 'Admin' });
    await db.doc(`users/${upperRoleUid}`).set({ role: 'ADMIN' });
    await db.doc(`users/${missingRoleMarkerUid}`).set({ name: 'No Role Field' });
    await db.doc(`admins/${missingRoleMarkerUid}`).set({ role: 'admin' });
    await db.doc(`users/${nonStringRoleViewerUid}`).set({ role: 123 });
    await db.doc(`users/${missingRoleViewerUid}`).set({ name: 'Viewer Without Role' });
  });

  const mixedRoleDb = testEnv.authenticatedContext(mixedRoleUid).firestore();
  const upperRoleDb = testEnv.authenticatedContext(upperRoleUid).firestore();
  const missingRoleMarkerDb = testEnv.authenticatedContext(missingRoleMarkerUid).firestore();
  const nonStringRoleViewerDb = testEnv.authenticatedContext(nonStringRoleViewerUid).firestore();
  const missingRoleViewerDb = testEnv.authenticatedContext(missingRoleViewerUid).firestore();

  await assertSucceeds(mixedRoleDb.doc('courses/course-mixed').set(validCoursePayload(mixedRoleUid)));
  await assertSucceeds(upperRoleDb.doc('courses/course-upper-role').set(validCoursePayload(upperRoleUid)));
  await assertSucceeds(missingRoleMarkerDb.doc('courses/course-fallback').set(validCoursePayload(missingRoleMarkerUid)));
  await assertFails(nonStringRoleViewerDb.doc('courses/course-bad-role').set(validCoursePayload(nonStringRoleViewerUid)));
  await assertFails(missingRoleViewerDb.doc('courses/course-no-role').set(validCoursePayload(missingRoleViewerUid)));
});

test('users/admins collections deny listing, cross-user reads, and client writes', async () => {
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID).firestore();
  const teacherAdminDb = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();

  await assertSucceeds(viewerDb.doc(`users/${VIEWER_UID}`).get());
  await assertFails(viewerDb.doc(`users/${USERS_ADMIN_UID}`).get());
  await assertFails(viewerDb.collection('users').get());
  await assertFails(teacherAdminDb.collection('users').get());
  await assertFails(viewerDb.doc(`users/${VIEWER_UID}`).set({ role: 'admin' }));
  await assertFails(viewerDb.doc(`admins/${VIEWER_UID}`).set({ role: 'admin' }));
});

test('invalid payloads, ghost fields, and orphan courseId are rejected even for admin', async () => {
  const adminDb = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.doc('homeworks/hw-1').set({
      courseId: 'course-1',
      title: 'Ghazal Summary',
      notes: 'Stanzas 1-4',
      dueDateEpochDay: 20000,
      dueTimeMinutes: 1020,
      priority: 'HIGH',
      type: 'HOMEWORK',
      completed: false,
      createdBy: TEACHER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.doc('homeworks/hw-bad-id').set({
      id: 'hw-bad-id',
      courseId: 'course-1',
      title: 'Bad',
      dueDateEpochDay: 20000,
      dueTimeMinutes: 1020,
      priority: 'HIGH',
      type: 'HOMEWORK',
      completed: false,
      createdBy: TEACHER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.doc('homeworks/hw-orphan').set({
      courseId: 'missing-course',
      title: 'Orphan',
      dueDateEpochDay: 20000,
      dueTimeMinutes: 1020,
      priority: 'HIGH',
      type: 'HOMEWORK',
      completed: false,
      createdBy: TEACHER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test('directory_people and school_events enforce auth, admin-only writes, and strict schema validation', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID, {
    email: 'ab1234@urduhss.local',
  }).firestore();
  const adminDb = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const validPerson = {
    name: 'Mr. Rashid Mahmood',
    roleType: 'STAFF',
    designationOrClass: 'Principal / Urdu Lecturer',
    identifier: 'tanveerulgani',
    subjectOrSection: 'Urdu Literature',
    contact: 'Office Block A',
    phone: '9425175543',
    mobile: '9425175543',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  const validEvent = {
    title: 'Annual Mushaira',
    description: 'Cultural gathering in the auditorium',
    category: 'EVENT',
    dateEpochDay: 20500,
    timeMinutes: 660,
    location: 'Main Auditorium',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection('directory_people').get());
  await assertFails(unauthDb.collection('school_events').get());

  // Admin can create, update, and delete
  await assertSucceeds(adminDb.doc('directory_people/person-1').set(validPerson));
  await assertSucceeds(adminDb.doc('school_events/event-1').set(validEvent));

  // Signed-in teacher can read shared directory and events, but cannot write
  await assertSucceeds(viewerDb.collection('directory_people').get());
  await assertSucceeds(viewerDb.collection('school_events').get());
  await assertFails(viewerDb.doc('directory_people/person-2').set({ ...validPerson, createdBy: VIEWER_UID }));
  await assertFails(viewerDb.doc('directory_people/person-1').update({ name: 'Tampered', updatedAt: now }));
  await assertFails(viewerDb.doc('directory_people/person-1').delete());
  await assertFails(viewerDb.doc('school_events/event-2').set({ ...validEvent, createdBy: VIEWER_UID }));
  await assertFails(viewerDb.doc('school_events/event-1').update({ title: 'Tampered', updatedAt: now }));
  await assertFails(viewerDb.doc('school_events/event-1').delete());

  // Invalid enums and ghost fields rejected even for Admin
  await assertFails(adminDb.doc('directory_people/person-bad-role').set({ ...validPerson, roleType: 'GUEST' }));
  await assertFails(adminDb.doc('directory_people/person-ghost').set({ ...validPerson, extraField: 'nope' }));
  await assertFails(adminDb.doc('school_events/event-bad-cat').set({ ...validEvent, category: 'PARTY' }));
  await assertFails(adminDb.doc('school_events/event-ghost').set({ ...validEvent, extraField: 'nope' }));

  // Admin update and delete succeed
  await assertSucceeds(adminDb.doc('directory_people/person-1').update({ contact: 'Staff Room 2', updatedAt: now }));
  await assertSucceeds(adminDb.doc('school_events/event-1').update({ location: 'Hall B', updatedAt: now }));
  await assertSucceeds(adminDb.doc('directory_people/person-1').delete());
  await assertSucceeds(adminDb.doc('school_events/event-1').delete());

  // Student record CRUD: signed-in users read, Admin only creates/updates/deletes
  const validStudent = {
    name: 'Ayaan Khan',
    roleType: 'STUDENT',
    designationOrClass: 'Class X',
    identifier: 'ROLL-101',
    subjectOrSection: 'A',
    contact: 'Imran Khan',
    phone: '9876543210',
    mobile: '9876543210',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(unauthDb.doc('directory_people/student-1').get());
  await assertSucceeds(adminDb.doc('directory_people/student-1').set(validStudent));
  await assertSucceeds(viewerDb.doc('directory_people/student-1').get());
  await assertSucceeds(viewerDb.collection('directory_people').get());
  await assertFails(viewerDb.doc('directory_people/student-2').set({ ...validStudent, createdBy: VIEWER_UID }));
  await assertFails(viewerDb.doc('directory_people/student-1').update({ subjectOrSection: 'B', updatedAt: now }));
  await assertFails(viewerDb.doc('directory_people/student-1').delete());
  await assertSucceeds(adminDb.doc('directory_people/student-1').update({ subjectOrSection: 'B', updatedAt: now }));
  await assertSucceeds(adminDb.doc('directory_people/student-1').delete());

  // Staff add/read/archive/delete: Admin only writes, signed-in reads, archived boolean validated
  const validStaff = {
    name: 'New Teacher',
    roleType: 'STAFF',
    designationOrClass: 'Ucch Madhyamik Shikshak',
    identifier: 'nt1001',
    subjectOrSection: 'Physics',
    contact: 'Varg-1',
    phone: '9988776655',
    mobile: '9988776655',
    archived: false,
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.doc('directory_people/staff_nt1001').set(validStaff));
  await assertSucceeds(viewerDb.doc('directory_people/staff_nt1001').get());
  await assertFails(viewerDb.doc('directory_people/staff_nt1001').update({ archived: true, updatedAt: now }));
  await assertFails(adminDb.doc('directory_people/staff_nt1001').update({ archived: 'yes', updatedAt: now }));
  await assertSucceeds(adminDb.doc('directory_people/staff_nt1001').update({ archived: true, updatedAt: now }));
  await assertSucceeds(adminDb.doc('directory_people/staff_nt1001').delete());

  // Expanded student record with subjectResults[]
  const expandedStudent = {
    name: 'Zoya Fatima',
    roleType: 'STUDENT',
    designationOrClass: 'Class 10th',
    identifier: '24',
    subjectOrSection: 'A',
    contact: 'Imran Khan',
    className: 'Class 10th',
    section: 'A',
    rollNumber: '24',
    admissionNumber: 'ADM-2026-014',
    fatherName: 'Imran Khan',
    motherName: 'Farhana Begum',
    samagraId: '123456789',
    apaarId: 'APAAR-998877',
    resultSummary: 'Pass · 178/200 (89.0%) · Grade A',
    subjectResults: [
      { subject: 'Urdu', marksObtained: '92', maxMarks: '100', grade: 'A+' },
      { subject: 'Maths', marksObtained: '86', maxMarks: '100', grade: 'A' },
    ],
    archived: false,
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.doc('directory_people/student-expanded').set(expandedStudent));
  await assertSucceeds(viewerDb.doc('directory_people/student-expanded').get());
  await assertFails(viewerDb.doc('directory_people/student-expanded').update({ resultSummary: 'Tampered', updatedAt: now }));
  await assertFails(adminDb.doc('directory_people/student-bad-subj').set({ ...expandedStudent, subjectResults: 'not-a-list' }));
  await assertSucceeds(adminDb.doc('directory_people/student-expanded').delete());

  // Full timetable entry editing fields in schedule_entries
  const fullEntry = {
    courseId: 'course-1',
    dayOfWeek: 1,
    startMinutes: 635,
    endMinutes: 690,
    room: '10th · Sec A',
    subject: 'Urdu Literature',
    period: 'I',
    className: '10th',
    section: 'Sec A',
    teacherName: 'Safeena Khan',
    teacherId: 'az5142',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.doc('schedule_entries/entry-full').set(fullEntry));
  await assertSucceeds(viewerDb.doc('schedule_entries/entry-full').get());
  await assertFails(viewerDb.doc('schedule_entries/entry-full').update({ subject: 'Hack', updatedAt: now }));
  await assertSucceeds(adminDb.doc('schedule_entries/entry-full').update({ subject: 'Physics', period: 'II', updatedAt: now }));
  await assertSucceeds(adminDb.doc('schedule_entries/entry-full').delete());
});

test('proxy_notices enforce auth, tanveerulgani admin-only writes, Roman periods I-VI, and strict schema', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID, {
    email: 'ab1234@urduhss.local',
  }).firestore();
  const adminDb = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const validNotice = {
    dateEpochDay: 20500,
    periodRoman: 'III',
    absentTeacher: 'Mr. Imran Qureshi',
    substituteTeacher: 'Mrs. Farah Siddiqui',
    classSectionSubject: 'Class XII · Sec A · Physics',
    note: 'Complete numericals 1-6',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection('proxy_notices').get());
  await assertFails(unauthDb.doc('proxy_notices/notice-1').set(validNotice));

  // Admin can create
  await assertSucceeds(adminDb.doc('proxy_notices/notice-1').set(validNotice));

  // Signed-in non-admin teacher can read in real time, cannot create/update/delete
  await assertSucceeds(viewerDb.collection('proxy_notices').get());
  await assertSucceeds(viewerDb.doc('proxy_notices/notice-1').get());
  await assertFails(viewerDb.doc('proxy_notices/notice-2').set({ ...validNotice, createdBy: VIEWER_UID }));
  await assertFails(viewerDb.doc('proxy_notices/notice-1').update({ substituteTeacher: 'Other', updatedAt: now }));
  await assertFails(viewerDb.doc('proxy_notices/notice-1').delete());

  // Invalid period, missing required field, and ghost field rejected even for Admin
  await assertFails(adminDb.doc('proxy_notices/notice-bad-period').set({ ...validNotice, periodRoman: 'VII' }));
  await assertFails(adminDb.doc('proxy_notices/notice-missing-sub').set({ ...validNotice, substituteTeacher: '' }));
  await assertFails(adminDb.doc('proxy_notices/notice-ghost').set({ ...validNotice, extraField: 'nope' }));

  // Admin update (preserving immutable createdBy/createdAt) and delete succeed
  await assertSucceeds(
    adminDb.doc('proxy_notices/notice-1').update({
      periodRoman: 'IV',
      substituteTeacher: 'Mr. Tariq Ansari',
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.doc('proxy_notices/notice-1').update({
      createdBy: VIEWER_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.doc('proxy_notices/notice-1').delete());
});

test('teacher_profiles allow signed-in get by doc ID, admin-only list and writes, and deny unauthenticated access', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID, {
    email: 'ab1234@urduhss.local',
  }).firestore();
  const adminDb = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const profile = {
    name: 'Mr. Tanveer Ul Gani',
    designation: 'Lecturer',
    panel: 'Higher Secondary',
    phone: '7000211588',
    mobile: '7000211588',
    subjectsTaught: 'Urdu Literature, English',
    welcomeText: 'Have a productive day at Govt Urdu HSS!',
    userId: 'tanveerulgani',
    email: 'tanveerulgani@urduhss.local',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  const az5135Db = testEnv.authenticatedContext('DtjcfdxoF8Zqm83oRb7kbpBnOqN2', {
    email: 'az5135@urduhss.local',
  }).firestore();

  // Unauthenticated denied
  await assertFails(unauthDb.doc('teacher_profiles/tanveerulgani').get());
  await assertFails(unauthDb.doc('teacher_profiles/tanveerulgani').set(profile));

  // Admin can create and list
  await assertSucceeds(adminDb.doc('teacher_profiles/tanveerulgani').set(profile));
  await assertSucceeds(adminDb.doc('teacher_profiles/az5135').set({
    ...profile,
    name: 'Alka Sharma',
    phone: '8839381818',
    mobile: '8839381818',
    userId: 'az5135',
    email: 'az5135@urduhss.local',
  }));
  await assertSucceeds(adminDb.collection('teacher_profiles').get());

  // Signed-in teacher can get profile doc by User ID (including az5135), but cannot list or write
  await assertSucceeds(viewerDb.doc('teacher_profiles/tanveerulgani').get());
  await assertSucceeds(az5135Db.doc('teacher_profiles/az5135').get());
  await assertFails(viewerDb.collection('teacher_profiles').get());
  await assertFails(az5135Db.collection('teacher_profiles').get());
  await assertFails(viewerDb.doc('teacher_profiles/ab1234').set({ name: 'Self', updatedAt: now }));
  await assertFails(az5135Db.doc('teacher_profiles/az5135').update({ welcomeText: 'Tampered', updatedAt: now }));
  await assertFails(viewerDb.doc('teacher_profiles/tanveerulgani').delete());

  // Reject ghost field even for Admin
  await assertFails(adminDb.doc('teacher_profiles/bad').set({ ...profile, extraField: 'nope' }));

  // Admin update (including list subjectsTaught and phone/mobile) and delete succeed
  await assertSucceeds(adminDb.doc('teacher_profiles/tanveerulgani').update({
    subjectsTaught: ['Urdu Literature', 'Arabic'],
    phone: '7000211588',
    mobile: '7000211588',
    welcomeText: 'Welcome back!',
    updatedAt: now,
  }));

  // Non-admin teacher can register/refresh ONLY their own fcmTokens + fcmUpdatedAt
  await assertSucceeds(az5135Db.doc('teacher_profiles/az5135').update({
    fcmTokens: ['fcm-device-token-123'],
    fcmUpdatedAt: now,
  }));
  await assertFails(az5135Db.doc('teacher_profiles/az5135').update({
    fcmTokens: ['fcm-device-token-123'],
    fcmUpdatedAt: now,
    name: 'Tampered',
  }));
  await assertFails(viewerDb.doc('teacher_profiles/az5135').update({
    fcmTokens: ['hijack-token'],
    fcmUpdatedAt: now,
  }));
  // Non-admin can create minimal doc with ONLY fcmTokens + fcmUpdatedAt for their own ID
  await assertSucceeds(viewerDb.doc('teacher_profiles/ab1234').set({
    fcmTokens: ['ab1234-token-1'],
    fcmUpdatedAt: now,
  }));
  await assertFails(viewerDb.doc('teacher_profiles/ab1234').set({
    fcmTokens: ['ab1234-token-1'],
    fcmUpdatedAt: now,
    name: 'Unauthorized',
  }));

  await assertSucceeds(adminDb.doc('teacher_profiles/tanveerulgani').delete());
  await assertSucceeds(adminDb.doc('teacher_profiles/az5135').delete());

  // Primary Admin UID and mixed-case /users/{uid}.role == 'Admin' match Resync Profile exact payloads
  const primaryUidDb = testEnv.authenticatedContext(PRIMARY_ADMIN_UID).firestore();
  const mixedRoleUid = 'resync-mixed-role-uid';
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${mixedRoleUid}`).set({ role: 'Admin' });
  });
  const mixedRoleAdminDb = testEnv.authenticatedContext(mixedRoleUid).firestore();
  const noEmailViewerDb = testEnv.authenticatedContext('no-email-viewer-uid').firestore();

  // Exact syncTeacherRoster create payload without optional subjectsTaught (like az6847)
  await assertSucceeds(
    primaryUidDb.doc('teacher_profiles/az6847').set({
      name: 'Sami Ahmed Naz',
      displayName: 'Sami Ahmed Naz',
      designation: 'Asstt Teacher (Science)',
      panel: 'Varg-3 Lab',
      userId: 'az6847',
      email: 'az6847@urduhss.local',
      phone: '8827574080',
      mobile: '8827574080',
      createdBy: PRIMARY_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Exact syncTeacherRoster update payload (never touches createdBy/createdAt/welcomeText)
  await assertSucceeds(
    mixedRoleAdminDb.doc('teacher_profiles/az6847').update({
      name: 'Sami Ahmed Naz',
      displayName: 'Sami Ahmed Naz',
      subjectsTaught: 'Lab',
      updatedAt: now,
    })
  );
  // Missing-email non-admin is cleanly denied without throwing evaluation error
  await assertFails(
    noEmailViewerDb.doc('teacher_profiles/az6847').update({
      fcmTokens: ['bad-token'],
      fcmUpdatedAt: now,
    })
  );
  // Clients still cannot write /users or /admins
  await assertFails(primaryUidDb.doc(`users/${PRIMARY_ADMIN_UID}`).set({ role: 'admin' }));
  await assertFails(primaryUidDb.doc(`admins/${PRIMARY_ADMIN_UID}`).set({ role: 'admin' }));
  await assertSucceeds(primaryUidDb.doc('teacher_profiles/az6847').delete());
});

test('notification_queue allows signed-in reads, admin-only writes, and strict schema validation', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID, {
    email: 'ab1234@urduhss.local',
  }).firestore();
  const adminDb = testEnv.authenticatedContext(TEACHER_ADMIN_UID, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const validAlert = {
    title: 'Proxy Notice · Period III',
    body: 'Mrs. Farah Siddiqui covering for Mr. Imran Qureshi (Class XII · Sec A · Physics)',
    topic: 'all_staff',
    type: 'PROXY_NOTICE',
    noticeId: 'notice-1',
    periodRoman: 'III',
    status: 'PENDING',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection('notification_queue').get());
  await assertFails(unauthDb.doc('notification_queue/alert-1').set(validAlert));

  // Admin can create, update, and delete
  await assertSucceeds(adminDb.doc('notification_queue/alert-1').set(validAlert));
  await assertSucceeds(adminDb.doc('notification_queue/test-1').set({
    title: 'Test Notification · Govt Urdu HSS',
    body: 'Push alerts are active for all signed-in staff.',
    topic: 'all_staff',
    type: 'TEST',
    status: 'PENDING',
    createdBy: TEACHER_ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  }));

  // Signed-in staff can listen/read alerts, cannot create/update/delete
  await assertSucceeds(viewerDb.collection('notification_queue').get());
  await assertSucceeds(viewerDb.doc('notification_queue/alert-1').get());
  await assertFails(viewerDb.doc('notification_queue/alert-2').set({ ...validAlert, createdBy: VIEWER_UID }));
  await assertFails(viewerDb.doc('notification_queue/alert-1').update({ status: 'SENT', updatedAt: now }));
  await assertFails(viewerDb.doc('notification_queue/alert-1').delete());

  // Invalid type/status and ghost fields rejected even for Admin
  await assertFails(adminDb.doc('notification_queue/bad-type').set({ ...validAlert, type: 'SPAM' }));
  await assertFails(adminDb.doc('notification_queue/bad-status').set({ ...validAlert, status: 'UNKNOWN' }));
  await assertFails(adminDb.doc('notification_queue/ghost').set({ ...validAlert, extraField: 'nope' }));

  await assertSucceeds(adminDb.doc('notification_queue/alert-1').update({ status: 'SENT', updatedAt: now }));
  await assertSucceeds(adminDb.doc('notification_queue/alert-1').delete());
});

test('schedule_entries batch sync succeeds when chunked by <=10 unique courses for alternate tanveerulgani UID', async () => {
  const adminUid = 'zucPxbw6yyV3CSg4AnLb9fC7GEk1';
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: 'tanveerulgani@urduhss.local',
  }).firestore();
  const usersAdminDb = testEnv.authenticatedContext(USERS_ADMIN_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // 1. Seed 25 tt_c_* courses in a single batch (courses has no exists() lookup)
  const courseBatch = adminDb.batch();
  for (let i = 0; i < 25; i++) {
    courseBatch.set(adminDb.doc(`courses/tt_c_${i}`), {
      name: `Subject ${i}`,
      code: `6th · I`,
      teacher: 'Teacher',
      room: 'Class 6th',
      credits: 1.0,
      targetGrade: 100.0,
      colorHex: 0xFF1D4ED8,
      createdBy: adminUid,
      createdAt: now,
      updatedAt: now,
    });
  }
  await assertSucceeds(courseBatch.commit());

  // 2. Putting >20 unique courseIds in a single batch fails due to Firestore's 20-doc exists() limit
  const oversizedBatch = adminDb.batch();
  for (let i = 0; i < 25; i++) {
    oversizedBatch.set(adminDb.doc(`schedule_entries/tt_s_big_${i}_d1`), {
      courseId: `tt_c_${i}`,
      dayOfWeek: 1,
      startMinutes: 635,
      endMinutes: 690,
      room: 'Class 6th',
      createdBy: adminUid,
      createdAt: now,
      updatedAt: now,
    });
  }
  await assertFails(oversizedBatch.commit());

  // 3. Grouping by unique courseId (max 10 per batch) succeeds for both email admin and /users/{uid} admin
  for (let start = 0; start < 25; start += 10) {
    const end = Math.min(start + 10, 25);
    const chunkBatch = adminDb.batch();
    for (let i = start; i < end; i++) {
      for (const day of [1, 2, 3, 4, 5, 6]) {
        chunkBatch.set(adminDb.doc(`schedule_entries/tt_s_${i}_d${day}`), {
          courseId: `tt_c_${i}`,
          dayOfWeek: day,
          startMinutes: 635,
          endMinutes: 690,
          room: 'Class 6th',
          createdBy: adminUid,
          createdAt: now,
          updatedAt: now,
        });
      }
    }
    await assertSucceeds(chunkBatch.commit());
  }

  const usersChunkBatch = usersAdminDb.batch();
  for (let i = 0; i < 10; i++) {
    usersChunkBatch.set(usersAdminDb.doc(`schedule_entries/tt_s_u_${i}_d1`), {
      courseId: `tt_c_${i}`,
      dayOfWeek: 1,
      startMinutes: 635,
      endMinutes: 690,
      room: 'Class 6th',
      createdBy: USERS_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  }
  await assertSucceeds(usersChunkBatch.commit());
});

