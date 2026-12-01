"""Turns the 1.21.11 source into source for Minecraft 26.x (run by the build workflow only).

26.x is unobfuscated and renamed a few things the mod uses:
  GuiGraphics -> GuiGraphicsExtractor, drawString -> text, render/renderBackground -> extractRenderState/extractBackground,
  KeyBindingHelper -> KeyMappingHelper, GLFW key constants -> InputConstants (26.3 dropped GLFW).
The dropped-mace-size mixins are left out, they hook rendering code that changed a lot.
"""
import json
import pathlib
import re

SRC = pathlib.Path("src/main/java/com/plutomacros")
RES = pathlib.Path("src/main/resources")

KEYS = {
    "GLFW.GLFW_KEY_RIGHT_SHIFT": "InputConstants.KEY_RSHIFT",
    "GLFW.GLFW_KEY_ESCAPE": "InputConstants.KEY_ESCAPE",
    "GLFW.GLFW_KEY_G": "InputConstants.KEY_G",
    "GLFW.GLFW_KEY_V": "InputConstants.KEY_V",
    "GLFW.GLFW_KEY_R": "InputConstants.KEY_R",
    "GLFW.GLFW_KEY_H": "InputConstants.KEY_H",
}

# drop the mace-size mixins and the helper interfaces they use (the hitbox mixin stays)
for name in ("ItemEntityRenderStateMixin.java", "ItemEntityRendererMixin.java"):
    f = SRC / "mixin" / name
    if f.exists():
        f.unlink()
duck = SRC / "duck"
if duck.is_dir():
    for f in duck.glob("*.java"):
        f.unlink()
    duck.rmdir()
mixins = RES / "plutomacros.mixins.json"
cfg = json.loads(mixins.read_text())
cfg["client"] = ["EntityPickRadiusMixin", "LivingEntityJumpDelayMixin", "MinecraftHitDelayMixin"]
mixins.write_text(json.dumps(cfg, indent="\t") + "\n")

for f in SRC.rglob("*.java"):
    s = f.read_text()
    o = s
    s = re.sub(r"\bGuiGraphics\b", "GuiGraphicsExtractor", s)
    s = s.replace(".drawString(", ".text(")
    s = s.replace("net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper",
                  "net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper")
    s = s.replace("KeyBindingHelper.registerKeyBinding(", "KeyMappingHelper.registerKeyMapping(")
    for a, b in KEYS.items():
        s = s.replace(a, b)
    s = s.replace("import org.lwjgl.glfw.GLFW;\n", "")
    if "InputConstants." in s and "import com.mojang.blaze3d.platform.InputConstants;" not in s:
        s = s.replace("\nimport ", "\nimport com.mojang.blaze3d.platform.InputConstants;\nimport ", 1)
    # 26.x takes the key code directly; the old "type" argument is gone from the 3-argument form
    s = re.sub(r"InputConstants\.Type\.KEYSYM,\s*(InputConstants\.KEY_)", r"\1", s)
    s = s.replace("InputConstants.Type.KEYSYM", "InputConstants.Type.KEYBOARD")
    if f.name == "PlutoScreen.java":
        s = s.replace("public void render(GuiGraphicsExtractor", "public void extractRenderState(GuiGraphicsExtractor")
        s = s.replace("public void renderBackground(GuiGraphicsExtractor", "public void extractBackground(GuiGraphicsExtractor")
        s = s.replace("super.render(g, mouseX, mouseY, delta);", "super.extractRenderState(g, mouseX, mouseY, delta);")
    if s != o:
        f.write_text(s)
print("ported for 26.x")
