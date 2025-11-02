import java.io.*;
import java.net.Socket;
import java.util.Scanner;
import javax.crypto.SecretKey;
import java.security.PublicKey;
import java.util.Base64;

public class Client {
    private ClientUI clientUI;
    private Socket socket;
    private BufferedWriter bufferedWriter;
    private BufferedReader bufferedReader;
    private String username;
    private Scanner sc;
    private boolean groupChat;
    private String chatter;
    
    private SecretKey aesKey;
    private PublicKey serverPublicKey;
    
    public Client(Socket socket) {
        try {
            groupChat = true;
            this.socket = socket;
            this.bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
            
            String publicKeyMessage = bufferedReader.readLine();
            if (publicKeyMessage != null && publicKeyMessage.startsWith("[RSA_PUBLIC_KEY]:")) {
                String publicKeyString = publicKeyMessage.substring(16);
                this.serverPublicKey = EncryptionUtil.stringToPublicKey(publicKeyString);
                System.out.println("Received server's public key!");
            }
            
            this.aesKey = EncryptionUtil.generateAESKey();
            System.out.println("AES key generated!");
            
            byte[] encryptedAESKey = EncryptionUtil.encryptAESKeyWithRSA(aesKey, serverPublicKey);
            String encryptedKeyBase64 = Base64.getEncoder().encodeToString(encryptedAESKey);
            bufferedWriter.write("[AES_KEY]:" + encryptedKeyBase64);
            bufferedWriter.newLine();
            bufferedWriter.flush();
            System.out.println("Sent encrypted AES key to server!");
            
            String confirmation = bufferedReader.readLine();
            if (confirmation != null && confirmation.equals("[KEY_EXCHANGE_SUCCESS]")) {
                System.out.println("Key exchange successful!");
            }
            
            System.out.print("Enter your Username: ");
            this.sc = new Scanner(System.in);
            this.username = sc.nextLine();
            
            String encryptedUsername = EncryptionUtil.encryptWithAES(username, aesKey);
            bufferedWriter.write(encryptedUsername);
            bufferedWriter.newLine();
            bufferedWriter.flush();
            
        } catch (Exception e) {
            closeEveryThing(socket, bufferedReader, bufferedWriter);
        }
    }
    
    public void sendMessages(String msg) {
        try {
            String messageToSend = "";
            
            if (msg.equals("")) {
                if (groupChat == false) {
                    groupChat = true;
                    System.out.println("Changed to group chat");
                } else {
                    System.out.println("Requesting user list...");
                    messageToSend = "";
                }
            } else if (groupChat == false) {
                messageToSend = "," + chatter + "," + username + "," + msg;
            } else {
                messageToSend = username + " : " + msg;
            }
            
            String encryptedMsg = EncryptionUtil.encryptWithAES(messageToSend, aesKey);
            bufferedWriter.write(encryptedMsg);
            bufferedWriter.newLine();
            bufferedWriter.flush();
            
        } catch (Exception e) {
            closeEveryThing(socket, bufferedReader, bufferedWriter);
        }
    }
    
    public void listenMessages() {
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    while (socket.isConnected()) {
                        String encryptedMsg = bufferedReader.readLine();
                        
                        if (encryptedMsg == null) {
                            closeEveryThing(socket, bufferedReader, bufferedWriter);
                            break;
                        }
                        
                        String msg = EncryptionUtil.decryptWithAES(encryptedMsg, aesKey);
                        System.out.println(msg);
                        
                        if (clientUI != null) {
                            clientUI.displayMessage(msg);
                        }
                    }
                } catch (Exception e) {
                    closeEveryThing(socket, bufferedReader, bufferedWriter);
                }
            }
        });
        thread.start();
    }
    
    public static void main(String[] args) throws IOException {
        Socket socket = new Socket("localhost", 5500);
        Client client = new Client(socket);
        client.clientUI = new ClientUI(client);
        client.listenMessages();
    }
    
    public void closeEveryThing(Socket socket, BufferedReader bufferedReader, BufferedWriter bufferedWriter) {
        try {
            if (bufferedReader != null) bufferedReader.close();
            if (bufferedWriter != null) bufferedWriter.close();
            if (socket != null) socket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

