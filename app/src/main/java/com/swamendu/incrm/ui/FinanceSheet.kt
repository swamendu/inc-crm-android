package com.swamendu.incrm.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
 * What the advisor actually needs: what the man earns, what leaves his hands,
 * and how much cover that means. The gap updates as you type.
 */
@Composable
fun FinanceSheet(customer: Customer, state: CrmState, onClose: () -> Unit) {
    var age by remember { mutableStateOf(if (customer.age > 0) customer.age.toString() else "") }
    var monthly by remember {
        mutableStateOf(
            if (customer.monthlyIncome > 0) customer.monthlyIncome.toInt().toString()
            else if (customer.annualIncome > 0) (customer.annualIncome / 12).toInt().toString()
            else ""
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
    val required = Hlv.required(ageN, annual, method)
    val gap = Hlv.gap(ageN, annual, coverN, method)

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Financial profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.height(420.dp).verticalScroll(rememberScrollState())) {
                Field("Age", age) { age = it.filter { c -> c.isDigit() }.take(2) }
                Field("Monthly income ₹", monthly) { monthly = it.filter { c -> c.isDigit() }.take(8) }
                Field("Monthly household expense ₹", expense) { expense = it.filter { c -> c.isDigit() }.take(8) }
                Field("Monthly EMI / loans ₹", emi) { emi = it.filter { c -> c.isDigit() }.take(8) }
                Field("Existing life cover ₹", cover) { cover = it.filter { c -> c.isDigit() }.take(10) }

                Spacer(Modifier.height(10.dp))
                Text("Method", fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("Age multiple", method == Hlv.METHOD_AGE_MULTIPLE) {
                        method = Hlv.METHOD_AGE_MULTIPLE
                    }
                    Chip("Income replacement", method == Hlv.METHOD_INCOME_REPLACEMENT) {
                        method = Hlv.METHOD_INCOME_REPLACEMENT
                    }
                }

                Spacer(Modifier.height(12.dp))
                Result("Monthly saving", if (monthlyN > 0) "₹" + ValueParser.format(saving) else "—")
                Result("Cover needed", if (annual > 0 && ageN > 0) "₹" + ValueParser.format(required) else "—")
                if (annual > 0 && ageN > 0) {
                    Text(
                        Hlv.working(ageN, annual, method),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Result("Gap after existing cover", if (annual > 0 && ageN > 0) "₹" + ValueParser.format(gap) else "—")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                customer.age = ageN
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
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(S.get("u.cancel")) } }
    )
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 10.5.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    )
}

@Composable
private fun Result(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
