package message.net.udp;

import message.net.core.Buffer;
import message.net.core.MessagePOJO;
import message.net.crypto.Decryptor;
import message.net.crypto.Encryptor;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.time.LocalDateTime;

public class StoreClientUDP {
    public static void main(String[] args) {
        int serverPort = 9000;

        Encryptor encryptor = new Encryptor(new Buffer<>(), new Buffer<>());
        Decryptor decryptor = new Decryptor(new Buffer<>(), new Buffer<>());

        try (DatagramSocket clientSocket = new DatagramSocket()) {
            clientSocket.setSoTimeout(2000);
            InetAddress IPAddress = InetAddress.getByName("localhost");

            long packetId = 1;

            while (true) {
                String text = "UDP Message #" + packetId + " at " + LocalDateTime.now();
                MessagePOJO msg = new MessagePOJO((byte)1, packetId, 1, 101, text);
                byte[] sendData = encryptor.entry_take(msg);

                boolean receivedACK = false;
                int attempts = 0;

                while (!receivedACK && attempts < 5) {
                    try {
                        attempts++;
                        System.out.println("Try " + attempts + " to send message №" + packetId);

                        DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, IPAddress, serverPort);
                        clientSocket.send(sendPacket);

                        byte[] receiveBuffer = new byte[2048];
                        DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                        clientSocket.receive(receivePacket);

                        receivedACK = true;
                        System.out.println("Message received");
                        packetId++;

                    } catch (SocketTimeoutException e) {
                        System.out.println("Server didn't answer, trying again");
                    }
                }

                Thread.sleep(3000);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}