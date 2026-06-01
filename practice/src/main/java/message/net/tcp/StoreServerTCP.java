package message.net.tcp;

import message.net.core.Buffer;
import message.net.core.MessagePOJO;
import message.net.crypto.Decryptor;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class StoreServerTCP {
    public static final int PORT = 8080;
    private static final List<MessagePOJO> messageStorage = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        try (ServerSocket s = new ServerSocket(PORT)) {
            while (true) {
                Socket socket = s.accept();
                try {
                    new ServeOneClient(socket);
                } catch (IOException e) {
                    socket.close();
                }
            }
        }
    }

    public static synchronized void saveMessage(MessagePOJO msg) {
        messageStorage.add(msg);
        System.out.println("\nNew message is saved:");
        System.out.println("ID: " + msg.getBPktId());
        System.out.println("Text: " + msg.getMessage());
    }
}

class ServeOneClient extends Thread {
    private final Socket socket;
    private final DataInputStream in;
    private final Decryptor decryptor;

    public ServeOneClient(Socket s) throws IOException {
        this.socket = s;
        this.in = new DataInputStream(socket.getInputStream());
        Buffer<byte[]> decInput = new Buffer<>();
        Buffer<MessagePOJO> decOutput = new Buffer<>();
        this.decryptor = new Decryptor(decInput, decOutput);
        start();
    }

    public void run() {
        try {
            while (true) {
                int length = in.readInt();
                if (length > 0) {
                    byte[] packetData = new byte[length];
                    in.readFully(packetData, 0, length);

                    MessagePOJO receivedMsg = decryptor.decrypt(packetData);

                    if (receivedMsg != null) {
                        StoreServerTCP.saveMessage(receivedMsg);
                    } else {
                        System.err.println("Message is damaged");
                    }
                }
            }
        } catch (EOFException e) {
            System.out.println("Client died");
        } catch (IOException e) {
            System.err.println("Connection lost");
        } finally {
            try { socket.close(); } catch (IOException e) { }
        }
    }
}