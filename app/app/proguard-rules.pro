# R8 moved parts of Kotlin multifile classes (e.g. CollectionsKt__MutableCollectionsJVMKt) to another
# package while their package-private superclass stayed: IllegalAccessError at start. Classes of the
# optimized packages (packageScope) stay in their packages.
-keeppackagenames kotlin.**,kotlinx.**,androidx.**
