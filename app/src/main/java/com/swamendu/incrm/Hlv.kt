package com.swamendu.incrm

/**
 * Human life value, following the two standard industry methods.
 *
 * 1. Age multiple, revised 2026: 18-30 -> 35x annual income, 31-35 -> 30x,
 *    36-40 -> 25x, 41-45 -> 20x, 46-50 -> 15x, 51-55 -> 10x, 56+ -> 5x.
 * 2. Income replacement: annual income x working years left.
 *
 * The arithmetic inside the published calculators is not disclosed, so this
 * does not claim to reproduce it. It reproduces the two documented methods and
 * shows the workings, so the number can be defended in front of a client.
 */
object Hlv {

    const val METHOD_AGE_MULTIPLE = 0
    const val METHOD_INCOME_REPLACEMENT = 1

    const val RETIREMENT_AGE = 60

    fun multiple(age: Int): Int = when {
        age <= 0 -> 10
        age <= 30 -> 35
        age <= 35 -> 30
        age <= 40 -> 25
        age <= 45 -> 20
        age <= 50 -> 15
        age <= 55 -> 10
        else -> 5
    }

    /** Income replacement: years left until retirement. */
    fun workingYears(age: Int): Int = (RETIREMENT_AGE - age).coerceIn(1, 45)

    /** Total cover the family would need. */
    fun required(age: Int, annualIncome: Double, method: Int): Double {
        if (annualIncome <= 0.0) return 0.0
        return when (method) {
            METHOD_INCOME_REPLACEMENT -> annualIncome * workingYears(age)
            else -> annualIncome * multiple(age)
        }
    }

    /** What is still missing once existing cover is counted. */
    fun gap(age: Int, annualIncome: Double, existingCover: Double, method: Int): Double =
        (required(age, annualIncome, method) - existingCover).coerceAtLeast(0.0)

    /** One line explaining the number, for the advisor to read out. */
    fun working(age: Int, annualIncome: Double, method: Int): String = when (method) {
        METHOD_INCOME_REPLACEMENT ->
            "${ValueParser.rupees(annualIncome)} × ${workingYears(age)} years to 60"
        else ->
            "${ValueParser.rupees(annualIncome)} × ${multiple(age)} (age ${age})"
    }

    fun methodName(method: Int): String = when (method) {
        METHOD_INCOME_REPLACEMENT -> "Income replacement"
        else -> "Age multiple"
    }
}
