package message.net.tcp;

import message.net.core.Buffer;
import message.net.core.MessagePOJO;
import message.net.crypto.Encryptor;

import java.io.*;
import java.net.InetAddress;
import java.net.Socket;
import java.time.LocalDateTime;

public class StoreClientTCP {

    public static void main(String[] args) throws InterruptedException, IOException {
        InetAddress addr = InetAddress.getByName("localhost");
        Buffer<MessagePOJO> inputBuf = new Buffer<>();
        Buffer<byte[]> outputBuf = new Buffer<>();
        Encryptor encryptor = new Encryptor(inputBuf, outputBuf);

        while (true) {
            try (Socket socket = new Socket(addr, 8080);
                 DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {


                long packetId = 1;

                while (true) {
                    MessagePOJO msg = new MessagePOJO(
                            (byte) 1,
                            packetId++,
                            1,
                            100,
                            "Hello! Time: " + LocalDateTime.now()
                    );

                    byte[] myPacket = encryptor.entry_take(msg);

                    out.writeInt(myPacket.length);
                    out.write(myPacket);
                    out.flush();

                    System.out.println("Sent message №" + (packetId - 1));

                    Thread.sleep(3000);
                }

            } catch (IOException e) {
                System.err.println("Server is unavailable, reconecting");
                Thread.sleep(3000);
            }
        }
    }
}