# DonutSMP Helper (Fabric 1.21.11)

Build locally (Java 21 + Gradle 9.2.1 installed):
    gradle build
Jar: build/libs/donutsmp-helper-1.1.0.jar  -> put into .minecraft/mods (with Fabric API 0.119.2+1.21.11)

Or push to GitHub: Actions -> build -> download artifact "donutsmp-helper-jar".

Config: .minecraft/config/donuthelper.json
  donorsUrl: optional URL returning [{"name":"..","amount":".."}]
  donors:    manual list used when no URL is set
