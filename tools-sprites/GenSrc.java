import java.util.zip.*; import java.io.*; import javax.imageio.ImageIO; import java.awt.image.BufferedImage;
public class GenSrc {
  static String rows(ZipFile z,String n) throws Exception {
    BufferedImage im=ImageIO.read(z.getInputStream(z.getEntry("assets/minecraft/textures/gui/sprites/hud/"+n+".png")));
    StringBuilder sb=new StringBuilder();
    for(int y=0;y<im.getHeight();y++){ StringBuilder r=new StringBuilder(); for(int x=0;x<im.getWidth();x++){ int c=im.getRGB(x,y); r.append((c>>>24)==0?"0":String.format("%08X",c)); if(x<im.getWidth()-1) r.append(' '); } sb.append("        \"").append(r).append("\",\n"); }
    return sb.toString();
  }
  public static void main(String[] a) throws Exception {
    ZipFile z=new ZipFile(a[0]);
    StringBuilder s=new StringBuilder();
    s.append("package com.blairdash.blueclient.mods;\n\nimport java.util.ArrayList;\nimport java.util.List;\n\n");
    s.append("/**\n * Vanilla's crosshair attack indicator, pixel for pixel (taken from the game's own hud/crosshair_attack_indicator_* sprites),\n * as filled rectangles so any version can draw it with a plain fill call. No Minecraft types here.\n * Vanilla draws the bar at (guiWidth/2 - 8, guiHeight/2 + 9); progress fills (int)(progress * 17) columns.\n */\n");
    s.append("public final class VanillaIndicator {\n    private VanillaIndicator() { }\n\n    public static final int W = 16, BAR_H = 4, FULL_H = 16;\n\n");
    s.append("    private static final String[] BACKGROUND = {\n"+rows(z,"crosshair_attack_indicator_background")+"    };\n");
    s.append("    private static final String[] PROGRESS = {\n"+rows(z,"crosshair_attack_indicator_progress")+"    };\n");
    s.append("    private static final String[] FULL = {\n"+rows(z,"crosshair_attack_indicator_full")+"    };\n\n");
    s.append("    private static int[][] parse(String[] rows) {\n        int[][] out = new int[rows.length][];\n        for (int y = 0; y < rows.length; y++) {\n            String[] p = rows[y].split(\" \");\n            out[y] = new int[p.length];\n            for (int x = 0; x < p.length; x++) out[y][x] = p[x].equals(\"0\") ? 0 : (int) Long.parseLong(p[x], 16);\n        }\n        return out;\n    }\n\n");
    s.append("    private static final int[][] BG = parse(BACKGROUND), PR = parse(PROGRESS), FU = parse(FULL);\n\n");
    s.append("    /** Rectangles {x1, y1, x2, y2, argb} for one sprite at (x, y), keeping only the first {@code cols} columns. */\n    private static void add(List<int[]> out, int[][] px, int x, int y, int cols) {\n        for (int row = 0; row < px.length; row++) {\n            int col = 0;\n            while (col < Math.min(cols, px[row].length)) {\n                int c = px[row][col];\n                if (c == 0) { col++; continue; }\n                int end = col + 1;\n                while (end < Math.min(cols, px[row].length) && px[row][end] == c) end++;\n                out.add(new int[] { x + col, y + row, x + end, y + row + 1, c });\n                col = end;\n            }\n        }\n    }\n\n");
    s.append("    /** The cooldown bar: background plus the filled part. progress is 0..1 (vanilla only draws it below 1). */\n    public static List<int[]> bar(int x, int y, float progress) {\n        List<int[]> out = new ArrayList<>();\n        add(out, BG, x, y, W);\n        add(out, PR, x, y, Math.max(0, Math.min(W, (int) (progress * 17.0f))));\n        return out;\n    }\n\n");
    s.append("    /** The \"ready to hit\" indicator shown when a living target is in reach at full charge. */\n    public static List<int[]> full(int x, int y) {\n        List<int[]> out = new ArrayList<>();\n        add(out, FU, x, y, W);\n        return out;\n    }\n}\n");
    try(Writer w=new OutputStreamWriter(new FileOutputStream(a[1]),"UTF-8")){ w.write(s.toString()); }
  }
}