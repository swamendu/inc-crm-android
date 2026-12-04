package com.swamendu.incrm.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Customer
import com.swamendu.incrm.Dates
import com.swamendu.incrm.Status
import com.swamendu.incrm.ValueParser
import com.swamendu.incrm.findDuplicate

@Composable
fun EditorPane(
    state: CrmState,
    id: String?,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val existing = state.byId(id)
    val isNew = existing == null

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var value by remember { mutableStateOf(existing?.value ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: Status.PENDING) }
    var policyNo by remember { mutableStateOf(existing?.policyNo ?: "") }
    var insurer by remember { mutableStateOf(existing?.insurer ?: "") }
    var product by remember { mutableStateOf(existing?.product ?: "") }
    var premium by remember { mutableStateOf(existing?.premium ?: "") }
    var sumAssured by remember { mutableStateOf(existing?.sumAssured ?: "") }
    var renewal by remember { mutableStateOf(existing?.renewalDate ?: "") }
    var source by remember { mutableStateOf(existing?.source ?: "") }
    var duplicateOf by remember { mutableStateOf<Customer?>(null) }

    fun applyTo(c: Customer) {
        c.name = name.trim()
        c.phone = phone.trim()
        c.address = address.trim()
        c.value = value.trim()
        c.status = status
        c.policyNo = policyNo.trim()
        c.insurer = insurer.trim()
        c.product = product.trim()
        c.premium = premium.trim()
        c.sumAssured = sumAssured.trim()
        c.renewalDate = renewal.trim()
        c.source = source.trim()
    }

    fun saveNew() {
        val c = Customer(
            id = System.currentTimeMillis().toString() + (100..999).random(),
            name = name.trim(),
            phone = phone.trim()
        )
        applyTo(c)
        c.log("Lead created")
        state.add(c)
        toast(ctx, "Lead added.")
        onClose()
    }

    fun mergeInto(target: Customer) {
        if (value.isNotBlank()) target.value = ValueParser.merge(target.value, value)
        if (premium.isNotBlank()) target.premium = ValueParser.merge(target.premium, premium)
        if (policyNo.isNotBlank() && target.policyNo.isBlank()) target.policyNo = policyNo
        if (insurer.isNotBlank() && target.insurer.isBlank()) target.insurer = insurer
        if (product.isNotBlank() && target.product.isBlank()) target.product = product
        if (renewal.isNotBlank() && target.renewalDate.isBlank()) target.renewalDate = renewal
        if (address.isNotBlank() && !target.address.contains(address)) {
            target.address = if (target.address.isBlank()) address else target.address + " | " + address
        }
        target.log("Merged a duplicate entry from the app")
        state.persist()
        toast(ctx, "Merged into the existing profile.")
    }


    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.ArrowBack, "Back")
            }
            Text(
                if (isNew) "New lead" else "Edit details",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (name.isBlank() && phone.isBlank()) {
                        toast(ctx, "Enter at least a name or a phone number.")
                        return@Button
                    }
                    if (isNew) {
                        val dup = state.customers.findDuplicate(phone, name)
                        if (dup != null) {
                            duplicateOf = dup
                        } else {
                            saveNew()
                        }
                    } else {
                        val c = existing ?: return@Button
                        applyTo(c)
                        c.log("Details edited")
                        c.updatedAt = System.currentTimeMillis()
                        state.persist()
                        toast(ctx, "Saved.")
                        onClose()
                    }
                }
            ) { Text(if (isNew) "Save lead" else "Save changes", fontSize = 12.sp) }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
        ) {
            SectionCard("Person") {
                Field("Name", name) { name = it }
                Field("Phone", phone, KeyboardType.Phone) { phone = it }
                Field("Address", address, lines = 2) { address = it }
                Field("Source (walk-in, referral…)", source) { source = it }
            }

            Spacer(Modifier.height(10.dp))

            SectionCard("Policy") {
                Field("Policy number", policyNo) { policyNo = it }
                Field("Insurer", insurer) { insurer = it }
                Field("Product / plan", product) { product = it }
                Field("Premium (₹)", premium, KeyboardType.Decimal) { premium = it }
                Field("Sum assured (₹)", sumAssured, KeyboardType.Decimal) { sumAssured = it }
                Field("Renewal date (dd/mm/yyyy)", renewal, KeyboardType.Number) { renewal = it }
                if (renewal.isNotBlank() && Dates.parseDay(renewal) == null) {
                    Text(
                        "Use dd/mm/yyyy, e.g. 31/03/2027",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            SectionCard("Purchased value") {
                Field("Value (₹) — you can write 5000 + 3000", value, KeyboardType.Text) { value = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Total: ₹" + ValueParser.format(ValueParser.total(value)),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.weight(1f))
                    Text("Status", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    StatusSelector(status, onSelect = { status = it })
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    val dup = duplicateOf
    if (dup != null) {
        AlertDialog(
            onDismissRequest = { duplicateOf = null },
            title = { Text("Already in the CRM", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${dup.name.ifBlank { "This contact" }} (${dup.phone.ifBlank { "no phone" }}) already exists. " +
                        "Merge this entry into that profile, or keep it as a separate record?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    mergeInto(dup)
                    duplicateOf = null
                    onClose()
                }) { Text("Merge") }
            },
            dismissButton = {
                TextButton(onClick = {
                    duplicateOf = null
                    saveNew()
                }) { Text("Keep separate") }
            }
        )
    }

}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    lines: Int = 1,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 11.5.sp) },
        singleLine = lines == 1,
        maxLines = if (lines == 1) 1 else lines + 2,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    )
}
