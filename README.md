# Ray Tracer

[![CI](https://github.com/amitsaxena-softdev/Ray-Tracer/actions/workflows/ci.yml/badge.svg)](https://github.com/amitsaxena-softdev/Ray-Tracer/actions/workflows/ci.yml)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-007396)](#quick-start)

A multithreaded CPU ray tracer written in plain Java, with no third-party dependencies. It renders spheres, planes and triangle meshes with Phong lighting, shadows, mirror reflections and anti-aliasing. A bounding volume hierarchy (BVH) makes rendering a 5,000-triangle model over 20× faster than testing every triangle.

![Showcase scene: a bunny mesh, a chrome sphere and two glossy spheres on a polished checkerboard floor](docs/images/showcase.png)

<sub>The showcase scene at 1600 × 900 pixels with 16 rays per pixel, rendered in 5.4 s on an Apple M1.</sub>

## Quick start

You need a JDK, version 17 or newer.

```bash
git clone https://github.com/amitsaxena-softdev/Ray-Tracer.git
cd Ray-Tracer
./gradlew run          # on Windows: gradlew.bat run
```

The first run downloads Gradle, which takes a minute. Then a window opens, and the image appears tile by tile as the threads finish them. To save a PNG instead:

```bash
./gradlew run --args="--output render.png --width 1920 --height 1080 --samples 4"
```

You can also skip the build: download `ray-tracer.jar` from the [latest release](https://github.com/amitsaxena-softdev/Ray-Tracer/releases/latest) and run `java -jar ray-tracer.jar`.

## Features

- **Geometry:** spheres, infinite planes, triangles, and triangle meshes loaded from Wavefront OBJ files
- **Lighting:** the Phong reflection model (ambient, diffuse and specular light) with hard shadows from point lights
- **Materials:** solid colors, a procedural checkerboard, and mirrors with recursive reflections
- **Acceleration:** a bounding volume hierarchy that lets rays skip whole groups of triangles
- **Anti-aliasing:** stratified supersampling, with one randomly placed ray per sub-pixel cell
- **Parallel rendering:** image tiles are rendered on all CPU cores, and the result is the same for any number of threads
- **App:** a command-line interface with a live preview window or PNG output

## Command-line options

| Option | Default | Description |
|---|---|---|
| `--scene NAME` | `showcase` | Scene to render: `showcase` or `classic` |
| `--width PIXELS` | `960` | Image width |
| `--height PIXELS` | `540` | Image height |
| `--samples N` | `3` | Anti-aliasing: N × N rays per pixel |
| `--threads N` | all cores | Number of render threads |
| `--output FILE` | | Save a PNG file instead of opening a window |
| `--no-bvh` | | Keep the bunny's triangles in a plain list, to compare the speed |
| `--help` | | List the options |

With the jar, pass the options directly, for example `java -jar ray-tracer.jar --scene classic --output classic.png`.

## How it works

For every pixel, the camera sends rays into the scene. Each ray is traced to the nearest object it hits, and the object's shader computes the color, which can take more rays:

```mermaid
flowchart LR
    camera["Camera<br/>N × N rays per pixel"] --> nearest["Find the nearest hit<br/>using the BVH"]
    nearest -- "nothing hit" --> sky["Background color"]
    nearest -- "hit" --> shader["Shader"]
    shader -- "shadow ray to each light" --> nearest
    shader -- "reflected ray (mirrors)" --> nearest
    shader --> pixel["Pixel color:<br/>average of its rays"]
```

- **Intersections** are solved analytically: a quadratic equation for spheres, the plane equation for planes, and the Möller–Trumbore algorithm for triangles.
- **Shadows:** for each light, the shader sends a shadow ray towards it. If something blocks the ray before it reaches the light, that light does not contribute. Shadow rays start slightly above the surface, because rounding errors would otherwise make surfaces shadow themselves ("shadow acne").
- **Reflections:** a mirror traces a new ray in the reflected direction and blends in its color. A depth limit stops rays that would bounce between two mirrors forever.
- **The BVH** is a binary tree of bounding boxes. Each node splits its triangles along the longest axis of its box, until a node holds at most 4 triangles. A ray that misses a node's box skips everything inside it, and once a hit is found, boxes behind it are skipped as well. Finding the nearest hit among n triangles therefore takes roughly log n box tests instead of n triangle tests.
- **Parallelism:** the image is cut into 32 × 32 pixel tiles that a thread pool renders independently. The random sample positions are seeded per tile, so the same settings always produce exactly the same image.

## Performance

The `classic` scene (the original course scene, with a 4,968-triangle bunny) at 640 × 480 pixels with 4 rays per pixel, median of three runs on an Apple M1 with 8 threads:

| Bunny triangles stored in | Render time |
|---|---|
| a plain list (`--no-bvh`) | 14.7 s |
| a BVH | 0.56 s |

The BVH is about **26× faster**, and both images are identical, pixel for pixel; a test checks this for both scenes. To reproduce it:

```bash
./gradlew run --args="--scene classic --width 640 --height 480 --samples 2 --output bvh.png"
./gradlew run --args="--scene classic --width 640 --height 480 --samples 2 --output list.png --no-bvh"
```

## Project structure

```text
src/main/java/raytracer
├── app      command-line app: options, scenes and the live preview window
├── core     camera, rays and hits, tiled parallel rendering, OBJ loader
│   └── def  scene, objects, point lights, plain-list and BVH accelerators
├── geom     sphere, plane, triangle and bounding boxes
├── math     vectors, points, colors and rays
└── shade    single color, checkerboard, Phong and mirror shaders
```

## Testing

```bash
./gradlew test
```

More than 120 JUnit tests cover the vector math, every intersection routine and shader, and the app end to end. Some of them:

- 2,000 random rays must find the same nearest hit with the BVH as with brute force.
- Both scenes must render identically with and without the BVH, and the image must not depend on the number of threads.
- A Phong-shaded floor must not shadow itself, and two facing mirrors must stop reflecting at the depth limit.
- The app must render a scene into a PNG file from the command line.

GitHub Actions builds and tests every pull request and every push to `main` on JDK 17, 21 and 25, and attaches a render of the showcase scene to each run.

## Background

This project started as the ray tracer assignment of the *Programmierung 2* course at Saarland University. The course provided a framework (vector math, camera, rendering loop, triangle intersection, bounding boxes and the interfaces). The assignment was to implement spheres, planes, the checkerboard and Phong shaders, the OBJ loader and the BVH.

Afterwards I turned the assignment into a standalone project:

- **Fixed the BVH.** A randomized comparison against brute force showed that my course version passed the course's tests, but never built a tree and could return the wrong triangle, or `null`, which crashed parts of the render:

  | Course version | Fixed |
  |---|---|
  | ![The classic scene with a garbled bunny and black tiles](docs/images/bvh-before.png) | ![The classic scene rendered correctly](docs/images/bvh-after.png) |

- **Fixed intersection edge cases**, each with a test: rays with a `-0.0` direction component missed every bounding box (`-0.0 < 0` is false, but `1 / -0.0` is −∞), triangles ignored the maximum ray distance, rays starting inside a sphere missed it, and Phong-shaded surfaces shadowed themselves.
- **Made the OBJ loader read real-world files:** faces with texture and normal indices, negative indices, polygons, and errors that name the line.
- **Added** mirror reflections, stratified anti-aliasing, parallel rendering at any image size, and the command-line app.
- **Set up the engineering around it:** a Gradle build, my own test suite in place of the course's tests, and continuous integration.

## Ideas for further work

- Smooth shading by interpolating vertex normals, instead of one normal per triangle
- Building the BVH with the surface area heuristic, for faster traversal
- Soft shadows from area lights, and refraction for glass
- Loading scenes from files instead of defining them in code

## Credits and license

The bunny model is the Stanford Bunny from the [Stanford 3D Scanning Repository](https://graphics.stanford.edu/data/3Dscanrep/).

This is a portfolio project without an open-source license, so all rights are reserved. The framework code provided by the course belongs to its authors.
