<p align="center"><img src="docs/assets/verification-hero.svg" alt="Animated shared-camera views of stand yaw, forward-back arm swing, and the matching ItemDisplay transform" width="100%"/></p>

<p align="center"><strong>Armor Stand ↔ ItemDisplay</strong><br/>Bidirectional pose conversion, verified in 3D.</p>

<p align="center"><a href="https://thelabcorner.github.io/armor-stand-display-transforms/">Demo</a></p>

## Status

The transform is derived from the 26.3 client renderer and checked with a hand-calculated fixture and randomized round trips. It has **not yet been visually compared in game**. The client uses different living/non-living item model resolution for the two entities, so some item components or resource packs may render differently even when the pose matches.

## Java

Build and install locally with `mvn install`, then use Maven coordinates `dev.thelabcorner:armor-stand-display-transforms:0.1.0-SNAPSHOT`. The library depends on JOML 1.10.8. Minecraft servers commonly supply JOML; do not bundle a conflicting copy. Inputs use world blocks and radians. Quaternions are `(x, y, z, w)`.

```java
var stand = new HandPoseConverter.Stand(0.8, -0.92, 0.8, 0, Math.PI, 0, 0);
var display = HandPoseConverter.toDisplay(stand);
var recovered = HandPoseConverter.toStand(display, 0); // choose the stand's yaw

var leftStand = new HandPoseConverter.Stand(0.8, -0.92, 0.8, 0, Math.PI, 0, 0,
        HandPoseConverter.Hand.LEFT);
var leftDisplay = HandPoseConverter.toDisplay(leftStand);
var leftRecovered = HandPoseConverter.toStand(leftDisplay, 0, HandPoseConverter.Hand.LEFT);
```

Spawn the display at `display.x/y/z`, set entity yaw and pitch to zero and billboard to FIXED, set its left rotation to `display.qx/qy/qz/qw`, right rotation to identity, scale to `(1,1,1)`, and item display context to `stand.hand().displayContext()`. Use the same item stack and components. Reverse conversion takes this normalized representation; caller must first compose entity rotation, display translation and rotations into a rigid world pose. It cannot faithfully reverse non-unit scale, reflection, shear, billboarding or animation. Do not discard such input and call the result exact.

## Derivation

Using column vectors and post-multiplication, at world entity anchor `T(p)`, the ordinary armor stand held-item matrix before the item model's own display transform is:

```
T(p) · Ry(π - yaw) · Rz(π) · T(0,-1.501,0)
· T(hand=right:(-5,2,0), left:(+5,2,0))/16 · Rz(armZ) · Ry(armY) · Rx(armX)
· Rx(-π/2) · Ry(π) · T(hand=right:(+1,2,-10), left:(-1,2,-10))/16
```

`Rz(π)` represents the renderer's `scale(-1,-1,1)` for geometry. The ItemDisplay renderer adds `Ry(π)` after the display transformation, so the conversion appends its inverse on the right. The translation before that cancellation is unchanged. The resulting orthonormal matrix is represented by one quaternion and unit scale. Inverse conversion algebraically isolates the arm rotation, obtains ZYX Euler angles, and recovers the anchor by subtracting the forward offset; Euler angles are not unique, especially at gimbal lock.

The left arm is the mirrored sibling arm: its model pivot is `(+5,2,0)/16`, and the item layer uses X offset `-1/16`; the right hand uses `(-5,2,0)/16` and `+1/16`. The pose chain is otherwise the same. Select the matching `THIRD_PERSON_LEFT_HAND` or `THIRD_PERSON_RIGHT_HAND` item context exactly once. The 26.3 client bytecode sources used for this trace are `LivingEntityRenderer.submit`, `ArmorStandRenderer.setupRotations`, `HumanoidModel.translateToHand`, `ModelPart.translateAndRotate`, `ItemInHandLayer.submitArmWithItem`, `DisplayRenderer.submit`, `DisplayRenderer.ItemDisplayRenderer.submitInner`, and `ArmedEntityRenderState`. This implementation covers the ordinary static case; small models, swings, use-item animations, hit wiggle and non-default entity scale are not included.

## Verification

Tests cover the old right-hand sift fixture, a mirrored left-hand fixture, basis direction, invalid quaternion and deterministic forward/inverse round trips. The browser page also checks both hands at multiple yaws and at gimbal lock. For visual validation, compare invisible marker stands and candidates at the same anchor with the same one-count stack, from multiple angles, using a cube-like item and a custom model. Repeat at several yaws. Avoid claiming visual parity until that comparison is performed.
