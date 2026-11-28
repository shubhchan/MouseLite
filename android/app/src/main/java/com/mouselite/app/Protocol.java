package com.mouselite.app;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
final class Protocol {
    static final int PORT=47123, VERSION=1, HELLO=1, MOVE=2, BUTTON=3, WHEEL=4, KEY=5, TEXT=6, RELEASE=7, PING=8;
    static final String UUID="d9b2e60a-8d45-4f79-a43b-40c52d614d2a";
    static byte[] packet(int t,int a,int b){return ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).putInt(t).putInt(a).putInt(b).array();}
}
