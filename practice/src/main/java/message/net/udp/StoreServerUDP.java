package message.net.udp;

import message.net.core.Buffer;
import message.net.core.MessagePOJO;
import message.net.crypto.Decryptor;
import message.net.crypto.Encryptor;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

public class StoreServerUDP {
    public static final int PORT = 9000;
    private static final List<MessagePOJO> messageStorage = new ArrayList<>();

    public static void main(String[] args) {
        Decryptor decryptor = new Decryptor(new Buffer<>(), new Buffer<>());
        Encryptor encryptor = new Encryptor(new Buffer<>(), new Buffer<>());

        try (DatagramSocket serverSocket = new DatagramSocket(PORT)) {
            byte[] receiveBuffer = new byte[2048];

            while (true) {
                DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                serverSocket.receive(receivePacket);

                byte[] data = new byte[receivePacket.getLength()];
                System.arraycopy(receivePacket.getData(), 0, data, 0, receivePacket.getLength());

                MessagePOJO msg = decryptor.decrypt(data);

                if (msg != null) {
                    System.out.println("Received: " + msg.getMessage());
                    saveMessage(msg);

                    MessagePOJO ack = new MessagePOJO((byte)2, msg.getBPktId(), 2, 0, "ACK_UDP");
                    byte[] ackBytes = encryptor.entry_take(ack);

                    InetAddress clientAddr = receivePacket.getAddress();
                    int clientPort = receivePacket.getPort();
                    DatagramPacket sendPacket = new DatagramPacket(ackBytes, ackBytes.length, clientAddr, clientPort);
                    serverSocket.send(sendPacket);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static synchronized void saveMessage(MessagePOJO msg) {
        messageStorage.add(msg);
    }
}