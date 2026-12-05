plugins { id("com.android.library") }
android { namespace="nl.tader.toolkit"; compileSdk=36
 defaultConfig { minSdk=27;  }
 testOptions { unitTests { isIncludeAndroidResources=true } }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 
}
dependencies { implementation("androidx.emoji2:emoji2-views:1.5.0");implementation("androidx.emoji2:emoji2-bundled:1.5.0");testImplementation("junit:junit:4.13.2");testImplementation("org.robolectric:robolectric:4.17") }

apply(plugin="maven-publish")
android { publishing { singleVariant("release") { withSourcesJar() } } }
afterEvaluate { extensions.configure<org.gradle.api.publish.PublishingExtension> { publications { create<org.gradle.api.publish.maven.MavenPublication>("release") { from(components["release"]); groupId="nl.tader"; artifactId="epoc-toolkit"; version="0.1.0-SNAPSHOT" } } } }
// CatalogCoverageTest scans the app modules' sources: make them test inputs so a new literal reruns it.
tasks.withType<Test>().configureEach { listOf("ssh","agenda","system","email","chat","word","sheet").forEach { m -> rootProject.file("$m/src/main/java").takeIf { it.isDirectory }?.let { inputs.dir(it).withPropertyName("catalogSources-$m").optional() } } }
