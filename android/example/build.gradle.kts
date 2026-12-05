plugins { id("com.android.application") }
android { namespace="nl.tader.example"; compileSdk=36
 defaultConfig { minSdk=27; applicationId="nl.tader.pocketoffice.example"; targetSdk=36; versionCode=1; versionName="0.1.0"; }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 
}
dependencies { implementation(project(":toolkit")); }
