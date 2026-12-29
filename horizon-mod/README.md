# Project Gargantua

**All of our mods in one jar, for CurseForge.** An original mod of the Project Gargantua pack. All rights reserved.

Nothing is copied into this folder. The build takes the code and files from the folders of the fourteen mods next door, so a change there is in the next build. Every part keeps its own id, so worlds made with the separate jars keep working. Never put this jar next to the separate ones.

| | |
|---|---|
| `build.gradle` | joins the mods; stops when two of them bring different files with the same name |
| `src/player` | a tour that plays the finished jar by itself in a fresh world: `./gradlew runPlayer -PdwJar=<jar>` |
| `page` | the text, avatar and pictures of the CurseForge page |

Steady Star is not part of it.
