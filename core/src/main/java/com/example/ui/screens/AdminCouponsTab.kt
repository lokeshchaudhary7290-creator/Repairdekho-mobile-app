package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OfferItem
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors

@Composable
fun AdminCouponsManagementTab(
    discountCodes: List<OfferItem>,
    onAddDiscountCode: (code: String, title: String, description: String, amount: Int, minOrder: Int) -> Unit,
    onUpdateDiscountCode: (code: String, amount: Int, description: String) -> Unit,
    onToggleDiscountCodeActive: (code: String, isActive: Boolean) -> Unit,
    onDeleteDiscountCode: (code: String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<OfferItem?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_coupons_tab"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PROMO COUPONS (${discountCodes.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy)
                    Text("Manage active discount codes across Room & Firestore", fontSize = 10.sp, color = Color(0xFF64748B))
                }
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_add_coupon_button")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Coupon", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (discountCodes.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.LocalOffer, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("No Discount Coupons", fontWeight = FontWeight.Bold, color = BrandDarkNavy, fontSize = 14.sp)
                        Text("Create a promo code using 'Add Coupon' above.", color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                }
            }
        } else {
            items(discountCodes, key = { it.couponCode }) { offer ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_coupon_card_${offer.couponCode}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color(0xFFECFDF5), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.LocalOffer, null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(offer.couponCode, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = BrandDarkNavy)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFFFF7ED)) {
                                        Text(
                                            text = offer.discountText,
                                            color = RepairDekhoOrange,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(offer.title, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
                                Text("Min Order ₹${offer.minOrderValue} • ${offer.description}", fontSize = 10.sp, color = Color(0xFF64748B))
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Switch(
                                checked = offer.isActive,
                                onCheckedChange = { onToggleDiscountCodeActive(offer.couponCode, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BrandGreen)
                            )
                            IconButton(
                                onClick = { editTarget = offer },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFEFF6FF), CircleShape)
                            ) {
                                Icon(Icons.Default.Edit, "Edit Coupon", tint = BrandBlue, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onDeleteDiscountCode(offer.couponCode) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFFEF2F2), CircleShape)
                            ) {
                                Icon(Icons.Default.Delete, "Delete Coupon", tint = BrandRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showAddDialog) {
        var code by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("200") }
        var minOrderText by remember { mutableStateOf("999") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Create Promo Coupon", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase() },
                        label = { Text("Coupon Code (e.g. SAVE200)") },
                        singleLine = true,
                        textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.Bold),
                        colors = repairDekhoTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        textStyle = TextStyle(color = BrandDarkNavy),
                        colors = repairDekhoTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        textStyle = TextStyle(color = BrandDarkNavy),
                        colors = repairDekhoTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Discount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minOrderText,
                            onValueChange = { minOrderText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Min Order (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (code.isNotBlank()) {
                            onAddDiscountCode(
                                code.trim().uppercase(),
                                title.trim().ifBlank { "Special Offer" },
                                description.trim().ifBlank { "Doorstep repair savings" },
                                amountText.toIntOrNull()?.coerceAtLeast(1) ?: 100,
                                minOrderText.toIntOrNull()?.coerceAtLeast(0) ?: 499
                            )
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange)
                ) {
                    Text("Save Coupon", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }

    editTarget?.let { offer ->
        var amountText by remember(offer.couponCode) { mutableStateOf(offer.discountAmount.toString()) }
        var descText by remember(offer.couponCode) { mutableStateOf(offer.description) }

        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("Edit ${offer.couponCode}", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Discount Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                        colors = repairDekhoTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descText,
                        onValueChange = { descText = it },
                        label = { Text("Description") },
                        textStyle = TextStyle(color = BrandDarkNavy),
                        colors = repairDekhoTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDiscountCode(
                            offer.couponCode,
                            amountText.toIntOrNull()?.coerceAtLeast(1) ?: offer.discountAmount,
                            descText.trim()
                        )
                        editTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    Text("Update", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editTarget = null }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }
}
