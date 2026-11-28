package com.mouselite.app;
import java.util.HexFormat;
public class ProtocolTest {
 public static void main(String[] args){
  String hello=HexFormat.of().formatHex(Protocol.packet(Protocol.HELLO,12345678,1));
  String move=HexFormat.of().formatHex(Protocol.packet(Protocol.MOVE,-12,30));
  if(!hello.equals("010000004e61bc0001000000")||!move.equals("02000000f4ffffff1e000000"))throw new AssertionError(hello+" "+move);
  System.out.println("Java packet fixtures passed");
 }
}
