import java.util.zip.*; import java.io.*; import javax.imageio.ImageIO; import java.awt.image.BufferedImage; import java.util.*;
public class Dump { public static void main(String[] a) throws Exception {
  ZipFile z=new ZipFile(a[0]);
  for(String n:new String[]{"crosshair_attack_indicator_background","crosshair_attack_indicator_progress","crosshair_attack_indicator_full","hotbar_attack_indicator_background","hotbar_attack_indicator_progress"}){
    ZipEntry e=z.getEntry("assets/minecraft/textures/gui/sprites/hud/"+n+".png"); if(e==null){ System.out.println(n+" MISSING"); continue; }
    BufferedImage im=ImageIO.read(z.getInputStream(e)); System.out.println(n+" "+im.getWidth()+"x"+im.getHeight());
    for(int y=0;y<im.getHeight();y++){ StringBuilder sb=new StringBuilder(); for(int x=0;x<im.getWidth();x++){ int c=im.getRGB(x,y); int al=c>>>24; sb.append(String.format("%08X ",c)); } if(im.getWidth()<=18) System.out.println(sb); }
  }
  // is there an mcmeta (nine-slice)?
  for(Enumeration<? extends ZipEntry> en=z.entries();en.hasMoreElements();){ ZipEntry e=en.nextElement(); if(e.getName().contains("attack_indicator")) System.out.println("entry "+e.getName()); }
}}