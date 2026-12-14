package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale

private val WelcomeEmerald = Color(0xFF12C997)
private val WelcomeBlue = Color(0xFF1677FF)
private val WelcomeTeal = Color(0xFF12C997)
private val WelcomeBackground = Color(0xFF071D2D)
private val WelcomePanel = Color(0xFF102D40)

@Composable
fun WelcomeScreen(onEnter: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WelcomeBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(104.dp),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF123D49),
                shadowElevation = 0.dp
            ) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.ic_hisabati_emerald),
                    contentDescription = "شعار حساباتي الرسمي",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "حساباتي",
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                text = "V4 EMERALD",
                color = WelcomeEmerald,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(26.dp))
            Text(
                text = "مرحباً بك!",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "كل أموالك… في مكان واحد",
                color = Color(0xFFE4F7F1),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "رفيقك الذكي لتنظيم حياتك المالية، ومتابعة دخلك ومصاريفك والتزاماتك بكل سهولة ووضوح.",
                color = Color(0xFFC8DAD4),
                fontSize = 14.sp,
                lineHeight = 23.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(26.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(containerColor = WelcomePanel),
                border = BorderStroke(1.dp, Color(0xFF28516A))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(17.dp)
                ) {
                    WelcomeFeature(Icons.Rounded.Payments, "إدارة الأموال", "الدخل والمصاريف والخزينة والديون", Color(0xFF25D5A4))
                    WelcomeFeature(Icons.Rounded.Analytics, "رؤية أوضح", "ميزانية منظمة وتقارير مالية مفصلة", Color(0xFF65A5FF))
                    WelcomeFeature(Icons.Rounded.Security, "تحكم واطمئنان", "تابع التزاماتك وطلباتك وسجلّك المالي", Color(0xFFFFC66D))
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onEnter,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WelcomeBlue,
                    contentColor = Color.White
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Text("ابدأ الآن", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.size(10.dp))
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = WelcomeTeal, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("إنشاء وتطوير", color = Color(0xFFB5CEC4), fontSize = 12.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "دهليس يوسف",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text("حساباتي V4  •  إصدارك المالي الذكي", color = Color(0xFF9FB7AE), fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WelcomeFeature(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1C4658),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
            }
        }
        Spacer(Modifier.size(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(
                description,
                color = Color(0xFFDCEBFF),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}
