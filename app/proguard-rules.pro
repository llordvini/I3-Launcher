-keep public class ohi.andre.consolelauncher.commands.main.raw.** { *; }
-keep public class ohi.andre.consolelauncher.commands.main.specific.** { *; }
-keep public class ohi.andre.consolelauncher.tuils.GenericFileProvider { *; }
-keep public class ohi.andre.consolelauncher.tuils.PrivateIOReceiver { *; }
-keep public class ohi.andre.consolelauncher.tuils.PublicIOReceiver { *; }
-keep class ohi.andre.consolelauncher.managers.** { *; }
-keep class ohi.andre.consolelauncher.managers.suggestions.HideSuggestionViewValues
-keep public class it.andreuzzi.comparestring2.**

-dontwarn ohi.andre.consolelauncher.commands.main.raw.**

-dontwarn javax.annotation.**
-dontwarn javax.inject.**
-dontwarn sun.misc.Unsafe
