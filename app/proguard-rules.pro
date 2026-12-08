# Keep persisted DataStore enums intact under R8 minification
-keep enum com.cadence.app.data.** { *; }

# Keep Android manifest components
-keep class com.cadence.app.MainActivity { *; }
-keep class com.cadence.app.ui.InterventionActivity { *; }
-keep class com.cadence.app.service.AppInterceptorService { *; }
