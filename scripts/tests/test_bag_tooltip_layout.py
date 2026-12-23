"""Exercise the actual shared layout with a recording canvas and tiny game API doubles."""
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from java_selection import find_jdk
from materialize_sources import ROOT

DOUBLES = {
    "net/minecraft/client/gui/Font.java": """package net.minecraft.client.gui;
        import java.util.*;
        import net.minecraft.network.chat.Component;
        import net.minecraft.util.FormattedCharSequence;
        public class Font {
          public int lineHeight=9;
          public int width(Component text){return text.getString().length()*6;}
          public int width(String text){return text.length()*6;}
          public List<FormattedCharSequence> split(Component text,int width) {
            return List.of(new FormattedCharSequence("first"), new FormattedCharSequence("second"));
          }
          public String plainSubstrByWidth(String text,int width){return text.substring(0,Math.min(text.length(),width/6));}
        }""",
    "net/minecraft/network/chat/Component.java": """package net.minecraft.network.chat;
        public record Component(String text){
          public static Component literal(String text){return new Component(text);}
          public static Component translatable(String text){return new Component(text);}
          public String getString(){return text;}
        }""",
    "net/minecraft/locale/Language.java": """package net.minecraft.locale;
        public class Language {
          public static Language getInstance(){return new Language();}
          public boolean has(String text){return true;}
        }""",
    "net/minecraft/util/FormattedCharSequence.java": """package net.minecraft.util;
        public record FormattedCharSequence(String text){}""",
    "net/minecraft/world/item/ItemStack.java": """package net.minecraft.world.item;
        import net.minecraft.network.chat.Component;
        public record ItemStack(int index,int count) {
          public int getCount(){return count;}
          public Component getHoverName(){return Component.literal("item "+index);}
        }""",
    "net/minecraft/world/inventory/tooltip/TooltipComponent.java": """package net.minecraft.world.inventory.tooltip;
        public interface TooltipComponent{}""",
    "buildcraft/petroleum/Petroleum.java": """package buildcraft.petroleum;
        final class Petroleum { static final String ID="buildcraftpetroleum"; }""",
}


class BagTooltipLayoutTest(unittest.TestCase):
    def test_native_shape_and_selection(self):
        try:
            jdk = find_jdk(17)
        except ValueError as exc:
            self.skipTest(str(exc))
        source = ROOT / "source-shared/src/main/java/buildcraft/petroleum"
        test = Path(__file__).with_name("BagTooltipLayoutTest.java")
        with tempfile.TemporaryDirectory() as output:
            work = Path(output)
            files = []
            for rel, code in DOUBLES.items():
                target = work / rel
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(code, encoding="utf-8")
                files.append(target)
            subprocess.run([jdk / "bin/javac", "-d", work, *files,
                            source / "BagTooltip.java", source / "BagTooltipLayout.java", test], check=True)
            subprocess.run([jdk / "bin/java", "-cp", work, "buildcraft.petroleum.BagTooltipLayoutTest"], check=True)
