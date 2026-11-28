package com.mouselite.app;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import java.io.*;
import java.net.*;
import java.util.UUID;
import java.util.concurrent.*;

final class Link {
    interface Status { void update(String text,boolean ready); }
    private final Status status;
    private final Object lock=new Object();
    private Session current;
    Link(Status status){this.status=status;}
    private final class Session implements Runnable {
        final BluetoothDevice device; final int code; final String mode;
        final BlockingQueue<byte[]> queue=new ArrayBlockingQueue<>(256);
        volatile boolean stopped, ready; volatile Closeable socket;
        Session(BluetoothDevice d,int c,String m){device=d;code=c;mode=m;}
        void closeSocket(){Closeable s=socket;if(s!=null)try{s.close();}catch(IOException ignored){}}
        void stop(){stopped=true;ready=false;closeSocket();queue.clear();}
        void install(Closeable s) throws IOException {socket=s;if(stopped){s.close();throw new IOException("Stopped");}}
        void report(String s,boolean r){synchronized(lock){if(current==this&&!stopped)status.update(s,r);}}
        public void run(){
            int retry=1;
            while(!stopped){
                try {
                    report("Connecting via "+mode+"...",false);
                    InputStream in; OutputStream out;
                    if(device==null){Socket s=new Socket();install(s);s.connect(new InetSocketAddress("127.0.0.1",Protocol.PORT),3000);s.setTcpNoDelay(true);s.setSoTimeout(5000);in=s.getInputStream();out=s.getOutputStream();}
                    else {BluetoothSocket s=device.createRfcommSocketToServiceRecord(UUID.fromString(Protocol.UUID));install(s);s.connect();in=s.getInputStream();out=s.getOutputStream();}
                    out.write(Protocol.packet(Protocol.HELLO,code,Protocol.VERSION));out.flush();
                    // A close from the watchdog bounds Bluetooth handshake waits too.
                    final Closeable handshakeSocket=socket;
                    ScheduledExecutorService watchdog=Executors.newSingleThreadScheduledExecutor();
                    ScheduledFuture<?> expiry=watchdog.schedule(()->{try{handshakeSocket.close();}catch(IOException ignored){}},5,TimeUnit.SECONDS);
                    int ack;try{ack=in.read();}finally{expiry.cancel(false);watchdog.shutdownNow();}
                    if(ack!=6){report("Pairing rejected. Check PC session code, then reconnect.",false);break;}
                    queue.clear();ready=true;retry=1;report("Connected via "+mode,true);
                    while(!stopped){byte[] p=queue.poll(2,TimeUnit.SECONDS);out.write(p==null?Protocol.packet(Protocol.PING,0,0):p);out.flush();}
                } catch(Exception e){if(!stopped)report("Connection lost; retrying in "+retry+"s",false);}
                finally{ready=false;closeSocket();queue.clear();}
                if(!stopped)try{Thread.sleep(retry*1000L);retry=Math.min(retry*2,8);}catch(InterruptedException ignored){}
            }
        }
    }
    void connect(BluetoothDevice d,int code,String mode){synchronized(lock){if(current!=null)current.stop();current=new Session(d,code,mode);new Thread(current,"MouseLite-link").start();}}
    void disconnect(){synchronized(lock){if(current!=null)current.stop();current=null;status.update("Disconnected",false);}}
    void send(int t,int a,int b){synchronized(lock){Session s=current;if(s==null||!s.ready)return;if(!s.queue.offer(Protocol.packet(t,a,b)) && t!=Protocol.MOVE && t!=Protocol.WHEEL){s.ready=false;s.closeSocket();}}}
}
