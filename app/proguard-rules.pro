# App-specific keep rules go here. Library rules ship with their AARs.

# Navigation finds the enum arguments of a route by class name.
-keep enum app.legenda.core.engine.session.SessionKind { *; }
-keep enum app.legenda.core.engine.model.UnitStep { *; }

# Widget taps create their callback by reflection.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
