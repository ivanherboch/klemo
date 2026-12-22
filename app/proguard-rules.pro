# Règles R8 minimales pour Klémo.
# Room, Compose, DataStore et les coroutines fournissent leurs propres règles (consumer rules).
# On conserve explicitement le constructeur de la base Room générée (instanciée via Class.forName).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
