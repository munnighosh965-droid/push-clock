# Third-party license notices

Power Clock bundles or links against the following open-source components.
All Power Clock code, artwork, branding, and alarm sounds are first-party and
original to this project; the bundled typefaces are open-source and credited
below.

| Component | Copyright | License |
| --- | --- | --- |
| AndroidX libraries (Core KTX, AppCompat, Lifecycle, Activity, Navigation, Room, DataStore, CameraX, Media3, SplashScreen, Compose UI/Foundation/Material 3, Material Icons) | The Android Open Source Project | Apache License 2.0 |
| Kotlin Standard Library | JetBrains s.r.o. and Kotlin contributors | Apache License 2.0 |
| kotlinx.coroutines | JetBrains s.r.o. | Apache License 2.0 |
| Dagger / Hilt | The Dagger Authors / Google LLC | Apache License 2.0 |
| MediaPipe Tasks Vision (`com.google.mediapipe:tasks-vision`) | Google LLC | Apache License 2.0 |
| MediaPipe Pose Landmarker Lite model (`pose_landmarker_lite.task`) | Google LLC | Apache License 2.0 |
| ZXing ("Zebra Crossing") core | ZXing authors | Apache License 2.0 |
| Sora typeface (`res/font/sora_*.ttf`) | Jonathan Barnabé / Sora Project Authors | SIL Open Font License 1.1 |
| Inter typeface (`res/font/inter_*.ttf`) | The Inter Project Authors | SIL Open Font License 1.1 |
| Instrument Serif typeface (`res/font/instrument_serif_*.ttf`) | Instrument / Instrument Serif Project Authors | SIL Open Font License 1.1 |
| JetBrains Mono typeface (`res/font/jetbrains_mono_*.ttf`) | JetBrains s.r.o. | SIL Open Font License 1.1 |
| Liquid Glass UI shader, optics & spring physics (`bilalgursen/liquid-glass`) | Bilal Abdullah Gürşen | MIT License |
| JUnit 4 (tests only) | JUnit contributors | Eclipse Public License 1.0 |
| Google Truth (tests only) | Google LLC | Apache License 2.0 |

## Apache License 2.0

The full text of the Apache License, Version 2.0 is available at:
<https://www.apache.org/licenses/LICENSE-2.0>

> Licensed under the Apache License, Version 2.0 (the "License"); you may
> not use these files except in compliance with the License. Unless required
> by applicable law or agreed to in writing, software distributed under the
> License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR
> CONDITIONS OF ANY KIND, either express or implied. See the License for the
> specific language governing permissions and limitations under the License.

## Eclipse Public License 1.0 (JUnit, test-only dependency)

Full text: <https://www.eclipse.org/legal/epl-v10.html>. JUnit is used only
in the test source sets and is not distributed inside the APK.

## SIL Open Font License 1.1 (bundled typefaces)

Full text: <https://openfontlicense.org/open-font-license-official-text/>.
The OFL permits bundling and redistribution inside an application, including
commercially, provided the fonts themselves are not sold on their own and the
copyright notice is retained.

The static and bundled font weights shipped here (`Sora`, `Inter`, `Instrument Serif`,
and `JetBrains Mono`) were obtained directly from upstream open-source Google Fonts /
JetBrains repositories without modification:

- `https://github.com/google/fonts/blob/main/ofl/sora/Sora%5Bwght%5D.ttf`
- `https://github.com/google/fonts/blob/main/ofl/inter/Inter%5Bopsz,wght%5D.ttf`
- `https://github.com/google/fonts/tree/main/ofl/instrumentserif`
- `https://github.com/JetBrains/JetBrainsMono`

## Model provenance

`app/src/main/assets/pose_landmarker_lite.task` was downloaded from Google's
official MediaPipe model repository:
`https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/latest/pose_landmarker_lite.task`
and is redistributed under Apache License 2.0 in accordance with its model
card.

## MIT License (Liquid Glass UI port)

Portions of the Liquid Glass shader math, optical constants, color tokens, and
spring physics in `ui/glass/` are ported to Kotlin/Compose/AGSL from
<https://github.com/bilalgursen/liquid-glass>:

> Copyright (c) Bilal Abdullah Gürşen
>
> Permission is hereby granted, free of charge, to any person obtaining a copy
> of this software and associated documentation files (the "Software"), to deal
> in the Software without restriction, including without limitation the rights
> to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
> copies of the Software, and to permit persons to whom the Software is
> furnished to do so, subject to the following conditions:
>
> The above copyright notice and this permission notice shall be included in all
> copies or substantial portions of the Software.
>
> THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
> IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
> FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
> AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
> LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
> OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
> SOFTWARE.

## Original first-party assets

- The Power Clock name, logo, adaptive icons, and wordmark are original. The
  typefaces used to set them are OFL-licensed and credited above.
- All eight alarm tones were synthesized from scratch by
  `tools/generate_sounds.py` (pure numpy synthesis) for this project and are
  royalty-free.
