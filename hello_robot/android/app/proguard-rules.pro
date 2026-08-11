# fastjson (pulled in by the PadBot SDK) references optional JAX-RS/Jersey
# classes that aren't on Android — safe to ignore.
-dontwarn javax.annotation.Priority
-dontwarn javax.ws.rs.**
-dontwarn org.glassfish.jersey.**
