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
import com.swamendu.incrm.Phone
import com.swamendu.incrm.S
import com.swamendu.incrm.Stage
import com.swamendu.incrm.ValueParser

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
    var altPhone by remember { mutableStateOf(existing?.altPhone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var district by remember { mutableStateOf(existing?.district ?: "") }
    var pincode by remember { mutableStateOf(existing?.pincode ?: "") }
    var stage by remember { mutableStateOf(existing?.stage ?: Stage.NEW) }
    var source by remember { mutableStateOf(existing?.source ?: "") }
    var manualValue by remember { mutableStateOf(existing?.manualValue ?: "") }
    var followUp by remember { mutableStateOf(existing?.followUpDate ?: "") }
    var policyNo by remember { mutableStateOf(existing?.policyNo ?: "") }
    var insurer by remember { mutableStateOf(existing?.insurer ?: "") }
    var policyProduct by remember { mutableStateOf(existing?.policyProduct ?: "") }
    var premium by remember { mutableStateOf(existing?.premium ?: "") }
    var paymentMode by remember { mutableStateOf(existing?.paymentMode ?: "") }
    var consentAt by remember { mutableStateOf(existing?.consentAt ?: 0L) }
    var maturityDate by remember { mutableStateOf(existing?.maturityDate ?: "") }
    var policyStart by remember { mutableStateOf(existing?.policyStart ?: "") }
    var household by remember { mutableStateOf(existing?.household ?: "") }
    var optedOut by remember { mutableStateOf(existing?.optedOut ?: false) }
    var optedOutAt by remember { mutableStateOf(existing?.optedOutAt ?: 0L) }
    var sumAssured by remember { mutableStateOf(existing?.sumAssured ?: "") }
    var renewal by remember { mutableStateOf(existing?.renewalDate ?: "") }
    var duplicateOf by remember { mutableStateOf<Customer?>(null) }

    fun applyTo(c: Customer) {
        c.name = name.trim()
        c.phone = phone.trim()
        c.altPhone = altPhone.trim()
        c.address = address.trim()
        c.district = district.trim()
        c.pincode = pincode.trim()
        c.stage = stage
        c.source = source.trim()
        c.manualValue = manualValue.trim()
        c.followUpDate = followUp.trim()
        c.policyNo = policyNo.trim()
        c.insurer = insurer.trim()
        c.policyProduct = policyProduct.trim()
        c.premium = premium.trim()
        c.paymentMode = paymentMode
        c.consentAt = consentAt
        c.optedOut = optedOut
        c.optedOutAt = optedOutAt
        c.sumAssured = sumAssured.trim()
        c.renewalDate = renewal.trim()
        c.maturityDate = maturityDate.trim()
        c.policyStart = policyStart.trim()
        c.household = household.trim()
        // the policy's sum assured IS the cover the customer already holds, so the
        // gap calculation should not need it typed a second time
        ValueParser.total(sumAssured).let { if (it > 0) c.existingCover = it }
    }

    fun saveNew() {
        val c = Customer(
            id = "c" + System.currentTimeMillis() + (100..999).random(),
            name = name.trim(),
            phone = phone.trim()
        )
        applyTo(c)
        c.log("Added manually")
        state.add(c)
        toast(ctx, "Customer added.")
        onClose()
    }

    fun mergeInto(target: Customer) {
        if (manualValue.isNotBlank()) target.manualValue = ValueParser.merge(target.manualValue, manualValue)
        if (premium.isNotBlank()) target.premium = ValueParser.merge(target.premium, premium)
        if (policyNo.isNotBlank() && target.policyNo.isBlank()) target.policyNo = policyNo
        if (insurer.isNotBlank() && target.insurer.isBlank()) target.insurer = insurer
        if (policyProduct.isNotBlank() && target.policyProduct.isBlank()) target.policyProduct = policyProduct
        if (renewal.isNotBlank() && target.renewalDate.isBlank()) target.renewalDate = renewal
        if (address.isNotBlank() && !target.address.contains(address)) {
            target.address = if (target.address.isBlank()) address else target.address + " | " + address
        }
        if (target.altPhone.isBlank() && altPhone.isNotBlank()) target.altPhone = altPhone
        target.log("Merged a duplicate entry added by hand")
        state.persist()
        toast(ctx, "Merged into the existing customer.")
        onClose()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, "Back") }
            Text(
                if (isNew) "New customer" else "Edit customer",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (name.isBlank() && Phone.normalise(phone).isEmpty()) {
                    toast(ctx, "Enter at least a name or a mobile number.")
                } else if (isNew) {
                    val dup = state.customers.firstOrNull {
                        Phone.normalise(it.phone).isNotEmpty() &&
                            Phone.normalise(it.phone) == Phone.normalise(phone)
                    }
                    if (dup != null) duplicateOf = dup else saveNew()
                } else {
                    val c = existing ?: return@Button
                    applyTo(c)
                    c.log("Details edited")
                    state.persist()
                    toast(ctx, "Saved.")
                    onClose()
                }
            }) { Text(if (isNew) "Save" else "Update", fontSize = 12.5.sp) }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)
        ) {
            SectionCard("Customer") {
                Field("Name", name) { name = it }
                Field("Mobile number", phone, KeyboardType.Phone) { phone = it }
                if (phone.isNotBlank() && !Phone.isValid(phone)) {
                    Text(
                        "That does not look like a 10-digit Indian mobile number.",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Field("Alternate phone", altPhone, KeyboardType.Phone) { altPhone = it }
                Field("Address", address, lines = 2) { address = it }
                Row {
                    Field("District", district, modifier = Modifier.weight(1f)) { district = it }
                    Spacer(Modifier.width(8.dp))
                    Field("Pincode", pincode, KeyboardType.Number, modifier = Modifier.weight(1f)) { pincode = it }
                }
                Field("Source (walk-in, referral…)", source) { source = it }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text("Stage", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    StageSelector(stage, onSelect = { stage = it })
                }
                Spacer(Modifier.height(8.dp))
                Field("Next follow-up (dd/mm/yyyy)", followUp, KeyboardType.Number) { followUp = it }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((label, days) in listOf("Today" to 0, "+3d" to 3, "+1w" to 7, "+1m" to 30)) {
                        Chip(label, false) {
                            followUp = Dates.formatDay(System.currentTimeMillis() + days * 86_400_000L)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            SectionCard("Household") {
                Field("Household name", household) { household = it }
                Text(
                    "Same words on each member groups them into one family",
                    fontSize = 9.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val others = if (household.isBlank()) emptyList() else
                    state.customers.filter {
                        it.id != existing?.id && it.household.isNotBlank() &&
                            it.household.trim().equals(household.trim(), true)
                    }
                if (others.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Also in this household",
                        fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (o in others.take(6)) {
                        Text(
                            o.name.ifBlank { o.phone } +
                                if (o.sumAssured.isNotBlank()) "  ·  ₹" + o.sumAssured else "",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val covered = others.sumOf { ValueParser.total(it.sumAssured) }
                    Text(
                        "Their existing cover: ₹" + ValueParser.compact(covered),
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            SectionCard("Consent to be contacted") {
                Text(
                    "Record when he agreed to be called or messaged. Leave it off and the app " +
                        "will still show him, but the record is what a complaint turns on.",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("Given", consentAt > 0L) {
                        consentAt = if (consentAt > 0L) 0L else System.currentTimeMillis()
                    }
                    Chip("Opted out", optedOut) {
                        optedOut = !optedOut
                        optedOutAt = if (optedOut) System.currentTimeMillis() else 0L
                    }
                    if (consentAt > 0L) {
                        Text(
                            com.swamendu.incrm.Dates.formatDay(consentAt),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            SectionCard("Insurance policy (optional)") {
                Field("Policy number", policyNo) { policyNo = it }
                Field("Modal premium (₹)", premium, KeyboardType.Decimal) { premium = it }
                Text(
                    "Payment mode - sets the grace period",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for ((code, label) in listOf(
                        "Y" to "Yearly", "H" to "Half", "Q" to "Quarter", "M" to "Monthly"
                    )) {
                        Chip(label, paymentMode == code) { paymentMode = code }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Field("Sum assured (₹)", sumAssured, KeyboardType.Decimal) { sumAssured = it }
                Field("Policy start (dd/mm/yyyy)", policyStart, KeyboardType.Number) { policyStart = it }
                Field("Renewal date (dd/mm/yyyy)", renewal, KeyboardType.Number) { renewal = it }
                Field("Maturity / payout date (dd/mm/yyyy)", maturityDate, KeyboardType.Number) { maturityDate = it }
                if (renewal.isNotBlank() && Dates.parseDay(renewal) == null) {
                    Text(
                        "Use dd/mm/yyyy, for example 31/03/2027",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    val dup = duplicateOf
    if (dup != null) {
        AlertDialog(
            onDismissRequest = { duplicateOf = null },
            title = { Text("Already in the CRM", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${dup.name.ifBlank { "This contact" }} (${Phone.pretty(dup.phone)}) already exists. " +
                        "Merge this entry into that customer, or keep it separate?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    mergeInto(dup)
                    duplicateOf = null
                }) { Text(S.get("u.merge")) }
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
    modifier: Modifier = Modifier,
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
        modifier = modifier.fillMaxWidth().padding(bottom = 6.dp)
    )
}
