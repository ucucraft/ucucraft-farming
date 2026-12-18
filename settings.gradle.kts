rootProject.name = "ucucraft-farming"

// Seeds, produce and their models come from Items; temperature from Weather; regions and belts from Natural Resources.
if (file("../ucucraft-items").isDirectory) includeBuild("../ucucraft-items")
if (file("../ucucraft-weather").isDirectory) includeBuild("../ucucraft-weather")
if (file("../ucucraft-natural-resources").isDirectory) includeBuild("../ucucraft-natural-resources")
