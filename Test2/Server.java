import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

public class Server {
    private ServerSocket serverSocket;
    private static KeyPair rsaKeyPair;
    private static PublicKey publicKey;
    private static PrivateKey privateKey;
    
    public Server(ServerSocket serverSocket) {
        this.serverSocket = serverSocket;
    }
    
    public void serverStart() {
        try {
            while (!serverSocket.isClosed()) {
                Socket socket = serverSocket.accept();
                System.out.println("New client connected!");
                
                ClientHandler clientHandler = new ClientHandler(socket, privateKey, publicKey);
                Thread thread = new Thread(clientHandler);
                thread.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public static void main(String[] args) throws IOException {
        try {
            rsaKeyPair = EncryptionUtil.generateRSAKeyPair();
            publicKey = rsaKeyPair.getPublic();
            privateKey = rsaKeyPair.getPrivate();
            
            System.out.println("Server RSA keys generated!");
            System.out.println("Public Key: " + EncryptionUtil.publicKeyToString(publicKey));
            
            ServerSocket serverSocket = new ServerSocket(5500);
            Server server = new Server(serverSocket);
            System.out.println("Server started on port 5500...");
            server.serverStart();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

