package message.net.tcp;

import message.net.core.Buffer;
import message.net.core.MessagePOJO;
import message.net.core.Store;
import message.net.crypto.Decryptor;
import message.net.crypto.Encryptor;
import message.net.db.MySqlProductDb;
import message.net.db.ProductDb;
import message.net.service.ProductService;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class StoreServerTCP {
    public static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        String dbUrl = "jdbc:mysql://localhost:3306/store_db";
        String dbUser = "root";
        String dbPass = "root";

        ProductDb db = new MySqlProductDb(dbUrl, dbUser, dbPass);
        ProductService service = new ProductService(db);
        Store store = new Store(service);

        try (ServerSocket s = new ServerSocket(PORT)) {
            System.out.println("TCP Server is running on port " + PORT);
            while (true) {
                Socket socket = s.accept();
                try {
                    new ServeOneClient(socket, store);
                } catch (IOException e) {
                    socket.close();
                }
            }
        }
    }
}

class ServeOneClient extends Thread {
    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Decryptor decryptor;
    private final Encryptor encryptor;
    private final Store store;

    public ServeOneClient(Socket s, Store store) throws IOException {
        this.socket = s;
        this.store = store;
        this.in = new DataInputStream(socket.getInputStream());
        this.out = new DataOutputStream(socket.getOutputStream());

        this.decryptor = new Decryptor(new Buffer<>(), new Buffer<>());
        this.encryptor = new Encryptor(new Buffer<>(), new Buffer<>());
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
                        System.out.println("TCP Received CMD: " + receivedMsg.getCType());

                        String resultText = store.proccessCommand(receivedMsg);

                        MessagePOJO responseMsg = new MessagePOJO(
                                (byte) 2,
                                receivedMsg.getBPktId(),
                                receivedMsg.getCType(),
                                receivedMsg.getBUserId(),
                                resultText
                        );

                        byte[] responseData = encryptor.entry_take(responseMsg);
                        out.writeInt(responseData.length);
                        out.write(responseData);
                        out.flush();
                    } else {
                        System.err.println("Message is damaged");
                    }
                }
            }
        } catch (EOFException e) {
            System.out.println("Client disconnected normally");
        } catch (IOException e) {
            System.err.println("Connection lost");
        } finally {
            try { socket.close(); } catch (IOException ignored) { }
        }
    }
}