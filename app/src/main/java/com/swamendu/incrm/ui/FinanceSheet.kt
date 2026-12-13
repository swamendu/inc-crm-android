package com.swamendu.incrm.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Hlv
import com.swamendu.incrm.S
import com.swamendu.incrm.ValueParser

/**
 * What the advisor needs: what the man earns, what leaves his hands, and how
 * much cover that means. Nothing is computed until age and income are in, so
 * the sheet never shows a row of dashes.
 */
@Composable
fun FinanceSheet(customer: Customer, state: CrmState, onClose: () -> Unit) {
    var age by remember { mutableStateOf(if (customer.age > 0) customer.age.toString() else "") }
    var dob by remember { mutableStateOf(customer.dob) }
    var monthly by remember {
        mutableStateOf(
            when {
                customer.monthlyIncome > 0 -> customer.monthlyIncome.toInt().toString()
                customer.annualIncome > 0 -> (customer.annualIncome / 12).toInt().toString()
                else -> ""
            }
        )
    }
    var expense by remember {
        mutableStateOf(if (customer.monthlyExpense > 0) customer.monthlyExpense.toInt().toString() else "")
    }
    var emi by remember {
        mutableStateOf(if (customer.monthlyEmi > 0) customer.monthlyEmi.toInt().toString() else "")
    }
    var cover by remember {
        mutableStateOf(if (customer.existingCover > 0) customer.existingCover.toInt().toString() else "")
    }
    var method by remember { mutableStateOf(customer.hlvMethod) }

    val ageN = age.toIntOrNull() ?: 0
    val monthlyN = monthly.toDoubleOrNull() ?: 0.0
    val expenseN = expense.toDoubleOrNull() ?: 0.0
    val emiN = emi.toDoubleOrNull() ?: 0.0
    val coverN = cover.toDoubleOrNull() ?: 0.0

    val annual = monthlyN * 12
    val saving = (monthlyN - expenseN - emiN).coerceAtLeast(0.0)
    val ready = ageN in 18..80 && annual > 0.0
    val required = Hlv.required(ageN, annual, method)
    val gap = Hlv.gap(ageN, annual, coverN, method)

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Financial profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {

                Field("Date of birth (dd/mm/yyyy)", dob, "Age follows from it, and never goes stale") {
                    dob = it
                    val computed = com.swamendu.incrm.Dates.ageFromDob(dob)
                    if (computed > 0) age = computed.toString()
                }
                Field("Age", age, "Used for the cover multiple") {
                    age = it.filter { ch -> ch.isDigit() }.take(2)
                }
                Field("Monthly income ₹", monthly, null) {
                    monthly = it.filter { ch -> ch.isDigit() }.take(8)
                }
                Field("Monthly household expense ₹", expense, null) {
                    expense = it.filter { ch -> ch.isDigit() }.take(8)
                }
                Field("Monthly EMI / loans ₹", emi, null) {
                    emi = it.filter { ch -> ch.isDigit() }.take(8)
                }
                Field("Existing life cover ₹", cover, null) {
                    cover = it.filter { ch -> ch.isDigit() }.take(10)
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Method",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("Age multiple", method == Hlv.METHOD_AGE_MULTIPLE) {
                        method = Hlv.METHOD_AGE_MULTIPLE
                    }
                    Chip("Income replacement", method == Hlv.METHOD_INCOME_REPLACEMENT) {
                        method = Hlv.METHOD_INCOME_REPLACEMENT
                    }
                }

                Spacer(Modifier.height(12.dp))
                if (ready) {
                    Result("Monthly saving", "₹" + ValueParser.format(saving), false)
                    Result("Max cover the insurer allows", "₹" + ValueParser.format(required), true)
                    Text(
                        Hlv.working(ageN, annual, method),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Result("Gap to that ceiling", "₹" + ValueParser.format(gap), true)

                    Spacer(Modifier.height(10.dp))
                    Text(
                        "FINANCIAL FREEDOM",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (expenseN > 0) {
                        val freedom = expenseN * 300
                        Result("Freedom corpus", "₹" + ValueParser.format(freedom), true)
                        Text(
                            "300 months of household expense. At 4% a year that pays " +
                                "₹" + ValueParser.format(expenseN) + " a month, drawing 4% a year. " +
                                "The capital is spent down over time; it is not preserved.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    } else {
                        Text(
                            "Enter the monthly household expense to see the corpus that ends the need to work.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        "Enter age and monthly income to see the saving, the cover needed and the gap.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = true,
                onClick = {
                    customer.age = ageN
                    customer.dob = dob.trim()
                    customer.monthlyIncome = monthlyN
                    customer.annualIncome = annual
                    customer.monthlyExpense = expenseN
                    customer.monthlyEmi = emiN
                    customer.existingCover = coverN
                    customer.hlvMethod = method
                    customer.log("Financial profile updated")
                    state.persist()
                    state.bump()
                    onClose()
                }
            ) { Text(S.get("u.save")) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(S.get("u.cancel")) } }
    )
}

@Composable
private fun Field(
    label: String,
    value: String,
    hint: String?,
    onChange: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(label, fontSize = 11.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (hint != null) {
            Text(
                hint,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun Result(label: String, value: String, strong: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            fontSize = if (strong) 14.sp else 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (strong) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
    }
}
