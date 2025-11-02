import java.io.*;
import java.net.Socket;
import java.util.HashSet;
import java.util.Queue;
import java.util.LinkedList;
import javax.crypto.SecretKey;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;

public class ClientHandler implements Runnable {
    private Socket socket;
    private static HashSet<ClientHandler> clientHandlers = new HashSet<>();
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;
    private String ClientUserName;
    private static Queue<String> messageQueue = new LinkedList<>();
    
    private SecretKey aesKey;
    private PrivateKey serverPrivateKey;
    private PublicKey serverPublicKey;
    
    public ClientHandler(Socket socket, PrivateKey privateKey, PublicKey publicKey) {
        try {
            this.socket = socket;
            this.serverPrivateKey = privateKey;
            this.serverPublicKey = publicKey;
            
            this.bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
            
            String publicKeyString = EncryptionUtil.publicKeyToString(serverPublicKey);
            bufferedWriter.write("[RSA_PUBLIC_KEY]:" + publicKeyString);
            bufferedWriter.newLine();
            bufferedWriter.flush();
            System.out.println("Sent public key to client");
            
            String encryptedAESKeyMessage = bufferedReader.readLine();
            if (encryptedAESKeyMessage != null && encryptedAESKeyMessage.startsWith("[AES_KEY]:")) {
                String encryptedKeyBase64 = encryptedAESKeyMessage.substring(9);
                byte[] encryptedAESKey = Base64.getDecoder().decode(encryptedKeyBase64);
                
                this.aesKey = EncryptionUtil.decryptAESKeyWithRSA(encryptedAESKey, serverPrivateKey);
                System.out.println("AES key received and decrypted!");
                
                bufferedWriter.write("[KEY_EXCHANGE_SUCCESS]");
                bufferedWriter.newLine();
                bufferedWriter.flush();
            }
            
            String encryptedUsername = bufferedReader.readLine();
            this.ClientUserName = EncryptionUtil.decryptWithAES(encryptedUsername, aesKey);
            
            clientHandlers.add(this);
            
            for (String msg : messageQueue) {
                String encryptedMsg = EncryptionUtil.encryptWithAES(msg, aesKey);
                bufferedWriter.write(encryptedMsg);
                bufferedWriter.newLine();
                bufferedWriter.flush();
            }
            
            String msg = "Server: " + ClientUserName + " has joined the chat!";
            broadCastMessage(msg);
            
        } catch (Exception e) {
            closeEveryThing(socket, bufferedReader, bufferedWriter);
        }
    }
    
    public void broadCastMessage(String msg) {
        System.out.println(msg);
        messageQueue.add(msg);
        
        for (ClientHandler clientHandler : clientHandlers) {
            if (clientHandler == this) continue;
            
            try {
                String encryptedMsg = EncryptionUtil.encryptWithAES(msg, clientHandler.aesKey);
                clientHandler.bufferedWriter.write(encryptedMsg);
                clientHandler.bufferedWriter.newLine();
                clientHandler.bufferedWriter.flush();
            } catch (Exception e) {
                closeEveryThing(socket, bufferedReader, bufferedWriter);
            }
        }
    }
    
    public void removeClientHandler() {
        clientHandlers.remove(this);
        broadCastMessage("Server: " + ClientUserName + " has left the chat!");
    }
    
    public void closeEveryThing(Socket socket, BufferedReader bufferedReader, BufferedWriter bufferedWriter) {
        removeClientHandler();
        try {
            if (bufferedReader != null) bufferedReader.close();
            if (bufferedWriter != null) bufferedWriter.close();
            if (socket != null) socket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public void run() {
        while (!socket.isClosed()) {
            try {
                String encryptedMsg = bufferedReader.readLine();
                
                if (encryptedMsg == null) {
                    closeEveryThing(socket, bufferedReader, bufferedWriter);
                    break;
                }
                
                String msgFromClient = EncryptionUtil.decryptWithAES(encryptedMsg, aesKey);
                
                if (msgFromClient.equals("")) {
                    int index = 1;
                    StringBuilder userList = new StringBuilder();
                    for (ClientHandler clientHandler : clientHandlers) {
                        userList.append(index++).append(". ").append(clientHandler.ClientUserName).append("\n");
                    }
                    String encrypted = EncryptionUtil.encryptWithAES(userList.toString(), aesKey);
                    bufferedWriter.write(encrypted);
                    bufferedWriter.newLine();
                    bufferedWriter.flush();
                } else if (msgFromClient.startsWith(",")) {
                    String[] details = msgFromClient.split(",");
                    String recipient = details[1].trim();
                    String sender = details[2].trim();
                    String message = details[3].trim();
                    
                    for (ClientHandler clientHandler : clientHandlers) {
                        if (clientHandler.ClientUserName.equals(recipient)) {
                            String privateMsg = sender + " (private): " + message;
                            String encrypted = EncryptionUtil.encryptWithAES(privateMsg, clientHandler.aesKey);
                            clientHandler.bufferedWriter.write(encrypted);
                            clientHandler.bufferedWriter.newLine();
                            clientHandler.bufferedWriter.flush();
                            break;
                        }
                    }
                } else {
                    broadCastMessage(msgFromClient);
                }
                
            } catch (Exception e) {
                closeEveryThing(socket, bufferedReader, bufferedWriter);
                break;
            }
        }
    }
}

