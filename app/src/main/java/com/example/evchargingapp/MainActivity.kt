//package com.example.evchargingapp
//
//import android.os.Bundle
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.compose.foundation.layout.fillMaxSize
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.Surface
//import androidx.compose.material3.Text
//import androidx.compose.runtime.Composable
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.tooling.preview.Preview
//import com.example.evchargingapp.ui.theme.EVChargingAppTheme
//
//class MainActivity : ComponentActivity() {
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContent {
//            EVChargingAppTheme {
//                // A surface container using the 'background' color from the theme
//                Surface(
//                    modifier = Modifier.fillMaxSize(),
//                    color = MaterialTheme.colorScheme.background
//                ) {
//                    Greeting("Android")
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun Greeting(name: String, modifier: Modifier = Modifier) {
//    Text(
//        text = "Hello $name!",
//        modifier = modifier
//    )
//}
//
//@Preview(showBackground = true)
//@Composable
//fun GreetingPreview() {
//    EVChargingAppTheme {
//        Greeting("Android")
//    }
//}


//deployment
//<?xml version="1.0" encoding="utf-8"?>
//<manifest xmlns:android="http://schemas.android.com/apk/res/android"
//xmlns:tools="http://schemas.android.com/tools">
//
//<!-- 🌐 Core Permissions -->
//<uses-permission android:name="android.permission.INTERNET" />
//<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
//<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
//<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
//<uses-permission android:name="android.permission.CAMERA" />
//<uses-feature android:name="android.hardware.camera" android:required="false" />
//<uses-permission
//android:name="android.permission.WRITE_EXTERNAL_STORAGE"
//tools:ignore="ScopedStorage" />
//
//<application
//android:allowBackup="true"
//android:requestLegacyExternalStorage="true"
//android:dataExtractionRules="@xml/data_extraction_rules"
//android:fullBackupContent="@xml/backup_rules"
//android:icon="@mipmap/ic_launcher"
//android:label="@string/app_name"
//android:networkSecurityConfig="@xml/network_security_config"
//android:roundIcon="@mipmap/ic_launcher_round"
//android:supportsRtl="true"
//android:theme="@style/Theme.AppCompat.Light.NoActionBar"
//android:usesCleartextTraffic="true"
//tools:targetApi="34">
//
//<!-- 🚀 Launcher -->
//<activity
//android:name=".RoleSelectActivity"
//android:exported="true"
//android:theme="@style/Theme.AppCompat.Light.NoActionBar">
//<intent-filter>
//<action android:name="android.intent.action.MAIN" />
//<category android:name="android.intent.category.LAUNCHER" />
//</intent-filter>
//</activity>
//
//<!-- 👤 EV Owner Flow -->
//<activity android:name=".OwnerLoginActivity" android:exported="false" />
//<activity android:name=".DashboardActivity" android:exported="false" />
//<activity android:name=".RegisterActivity" android:exported="false" />
//<activity android:name=".ProfileActivity" android:exported="false" />
//<activity android:name=".ReservationActivity" android:exported="false" />
//<activity android:name=".ReservationSummaryActivity" android:exported="false" />
//<activity android:name=".QRCodeActivity" android:exported="false" />
//<activity android:name=".ViewBookingsActivity" android:exported="false" />
//<activity android:name=".ViewHistoryActivity" android:exported="false" />
//
//<!-- ⚙️ Operator Flow -->
//<activity android:name=".OperatorLoginActivity" android:exported="true" />
//<activity android:name=".OperatorActivity" android:exported="false" />
//
//<!-- 🗺 Google Maps -->
//<meta-data
//android:name="com.google.android.geo.API_KEY"
//android:value="${MAPS_API_KEY}" />
//
//<!-- 🔳 ZXing QR Scanner -->
//<activity
//android:name="com.journeyapps.barcodescanner.CaptureActivity"
//android:exported="false"
//android:screenOrientation="portrait"
//tools:replace="android:screenOrientation" />
//</application>
//</manifest>
