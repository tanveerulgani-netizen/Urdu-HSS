package com.example.data

import java.util.Locale

data class CourseGradeSummary(
    val course: CourseEntity,
    val percentage: Double?,
    val letterGrade: String,
    val gpaPoints: Double?,
    val gradeCount: Int,
    val totalWeightUsed: Double,
)

data class SemesterGpaSummary(
    val cumulativeGpa: Double?,
    val averagePercentage: Double?,
    val totalCredits: Double,
    val gradedCredits: Double,
    val gradedCourseCount: Int,
    val courseSummaries: List<CourseGradeSummary>,
)

object GradeCalculator {
    fun entryPercentage(grade: GradeEntity): Double {
        if (grade.scoreTotal <= 0.0) return 0.0
        return (grade.scoreEarned / grade.scoreTotal) * 100.0
    }

    fun percentageToLetter(percentage: Double?): String {
        if (percentage == null) return "—"
        return when {
            percentage >= 93.0 -> "A"
            percentage >= 90.0 -> "A-"
            percentage >= 87.0 -> "B+"
            percentage >= 83.0 -> "B"
            percentage >= 80.0 -> "B-"
            percentage >= 77.0 -> "C+"
            percentage >= 73.0 -> "C"
            percentage >= 70.0 -> "C-"
            percentage >= 67.0 -> "D+"
            percentage >= 63.0 -> "D"
            percentage >= 60.0 -> "D-"
            else -> "F"
        }
    }

    fun percentageToGpaPoints(percentage: Double?): Double? {
        if (percentage == null) return null
        return when {
            percentage >= 93.0 -> 4.0
            percentage >= 90.0 -> 3.7
            percentage >= 87.0 -> 3.3
            percentage >= 83.0 -> 3.0
            percentage >= 80.0 -> 2.7
            percentage >= 77.0 -> 2.3
            percentage >= 73.0 -> 2.0
            percentage >= 70.0 -> 1.7
            percentage >= 67.0 -> 1.3
            percentage >= 63.0 -> 1.0
            percentage >= 60.0 -> 0.7
            else -> 0.0
        }
    }

    fun summarizeCourse(course: CourseEntity, grades: List<GradeEntity>): CourseGradeSummary {
        val validGrades = grades.filter { it.scoreTotal > 0.0 }
        if (validGrades.isEmpty()) {
            return CourseGradeSummary(
                course = course,
                percentage = null,
                letterGrade = "—",
                gpaPoints = null,
                gradeCount = 0,
                totalWeightUsed = 0.0,
            )
        }
        val positiveWeightSum = validGrades.sumOf { it.weight.coerceAtLeast(0.0) }
        val weightedPercentage = if (positiveWeightSum > 0.0) {
            validGrades.sumOf { entryPercentage(it) * it.weight.coerceAtLeast(0.0) } / positiveWeightSum
        } else {
            val totalEarned = validGrades.sumOf { it.scoreEarned }
            val totalPossible = validGrades.sumOf { it.scoreTotal }
            if (totalPossible > 0.0) (totalEarned / totalPossible) * 100.0 else 0.0
        }
        return CourseGradeSummary(
            course = course,
            percentage = weightedPercentage,
            letterGrade = percentageToLetter(weightedPercentage),
            gpaPoints = percentageToGpaPoints(weightedPercentage),
            gradeCount = validGrades.size,
            totalWeightUsed = positiveWeightSum,
        )
    }

    fun summarizeSemester(
        courses: List<CourseEntity>,
        allGrades: List<GradeEntity>,
    ): SemesterGpaSummary {
        val gradesByCourse = allGrades.groupBy { it.courseId }
        val summaries = courses.map { course ->
            summarizeCourse(course, gradesByCourse[course.id].orEmpty())
        }
        val graded = summaries.filter { it.percentage != null && it.gpaPoints != null }
        val totalCredits = courses.sumOf { it.credits.coerceAtLeast(0.0) }
        val gradedCredits = graded.sumOf { it.course.credits.coerceAtLeast(0.0) }

        val cumulativeGpa = when {
            graded.isEmpty() -> null
            gradedCredits > 0.0 -> graded.sumOf { it.gpaPoints!! * it.course.credits.coerceAtLeast(0.0) } / gradedCredits
            else -> graded.map { it.gpaPoints!! }.average()
        }
        val averagePercentage = when {
            graded.isEmpty() -> null
            gradedCredits > 0.0 -> graded.sumOf { it.percentage!! * it.course.credits.coerceAtLeast(0.0) } / gradedCredits
            else -> graded.map { it.percentage!! }.average()
        }

        return SemesterGpaSummary(
            cumulativeGpa = cumulativeGpa,
            averagePercentage = averagePercentage,
            totalCredits = totalCredits,
            gradedCredits = gradedCredits,
            gradedCourseCount = graded.size,
            courseSummaries = summaries,
        )
    }

    /**
     * Computes the percentage needed on an upcoming weighted assessment to achieve [targetPercent].
     */
    fun requiredScoreForTarget(
        currentWeightedPercent: Double?,
        currentWeightUsed: Double,
        upcomingWeight: Double,
        targetPercent: Double,
    ): Double? {
        if (upcomingWeight <= 0.0) return null
        val existingPercent = currentWeightedPercent ?: return targetPercent
        val existingWeight = currentWeightUsed.coerceAtLeast(0.0)
        if (existingWeight == 0.0) return targetPercent
        return ((targetPercent * (existingWeight + upcomingWeight)) - (existingPercent * existingWeight)) / upcomingWeight
    }

    fun formatPercent(value: Double?): String =
        if (value == null) "—" else String.format(Locale.getDefault(), "%.1f%%", value)

    fun formatGpa(value: Double?): String =
        if (value == null) "—.—" else String.format(Locale.getDefault(), "%.2f", value)

    fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(Locale.getDefault(), "%.1f", value)
}
