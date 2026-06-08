package message.net.udp;

import message.net.core.Buffer;
import message.net.core.MessagePOJO;
import message.net.core.Store;
import message.net.crypto.Decryptor;
import message.net.crypto.Encryptor;
import message.net.db.MySqlProductDb;
import message.net.db.ProductDb;
import message.net.service.ProductService;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

public class StoreServerUDP {
    public static final int PORT = 9000;

    public static void main(String[] args) {
        String dbUrl = "jdbc:mysql://localhost:3306/store_db";
        String dbUser = "root";
        String dbPass = "root";

        ProductDb db = new MySqlProductDb(dbUrl, dbUser, dbPass);
        ProductService service = new ProductService(db);
        Store store = new Store(service);

        Decryptor decryptor = new Decryptor(new Buffer<>(), new Buffer<>());
        Encryptor encryptor = new Encryptor(new Buffer<>(), new Buffer<>());

        try (DatagramSocket serverSocket = new DatagramSocket(PORT)) {
            byte[] receiveBuffer = new byte[2048];
            System.out.println("UDP Server is running on port " + PORT);

            while (true) {
                DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                serverSocket.receive(receivePacket);

                byte[] data = new byte[receivePacket.getLength()];
                System.arraycopy(receivePacket.getData(), 0, data, 0, receivePacket.getLength());

                MessagePOJO msg = decryptor.decrypt(data);

                if (msg != null) {
                    System.out.println("UDP Received CMD: " + msg.getCType());

                    String resultText = store.proccessCommand(msg);
                    MessagePOJO ack = new MessagePOJO(
                            (byte) 2,
                            msg.getBPktId(),
                            msg.getCType(),
                            msg.getBUserId(),
                            resultText
                    );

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
}