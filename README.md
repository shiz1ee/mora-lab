# MORA LAB

A desktop simulation lab built with Java, LWJGL, OpenGL 3.3 and Dear ImGui.

![Particle Sandbox](screenshots/particles.png)

![Solar system](screenshots/solar.png)

![Game of life](screenshots/life.png)

# Zine 
![Zine](zine/Zine.png)

## Simulations

- **Particle Sandbox:** gravity, damping, and a cursor gravity well and presets.
- **Solar System:** fragments collide and form planets.
- **Game of Life:** draw cells, load patterns and step through generations.

## Features

- Three simulations, switchable from the sidebar.
- Particle presets: Zero gravity, rain, blackhole, snowfall.
- Adjustable particle cound, size, gravity, damping, color and brightness.
- Solar system with up to 16,384 starting fragments and speed controls.
- Life patterns: Glider, Blinker, Pulsar, Gosper gun, pllus Randomize and clear.
- Optional vsync.

## Controls
| Input       | Particles / Solar | Game of Life   |
|-------------|-------------------|----------------|
| Left Mouse  | Toggle Pull       | Erase          |
| Right Mouse | Hold To Repel     | Erase          |
| P           | Pause / Resume    | Pause / Resume |

## Run it (Windows)

Download the zip from Releases, extract it and open "Mora Lab.exe".

## Build from source
Needs JDK 21.
```
    .\gradlew.bat run
```

## Credits
- [LWJGL](https://www.lwjgl.org/)
- [Dear ImGui](https://github.com/ocornut/imgui) via [imgui-java](https://github.com/SpaiR/imgui-java)
- [JOML](https://github.com/JOML-CI/JOML)
- [Inter font](https://github.com/rsms/inter), SIL Open Font License
