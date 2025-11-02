import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.util.Scanner;

public class Client {

	private ClientUI clientUI;
	private Socket socket;
	private BufferedWriter bufferedWriter;
	private BufferedReader bufferedReader;
	private String username;
	private Scanner sc;
	private boolean groupChat;
	private String chatter;

	public Client(Socket socket) {
		try {
			groupChat = true;
			this.socket = socket;
			this.bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
			System.out.print("Enter your Username: ");
			this.sc = new Scanner(System.in);
			this.username = sc.nextLine();

			// NOTE: This sends the username to the server
			bufferedWriter.write(username);
			bufferedWriter.newLine();
			bufferedWriter.flush();

		} catch (Exception e) {
			closeEveryThing(socket, bufferedReader, bufferedWriter);
		}
	}

	public Client() {
		System.out.println("Default Constructor");
	}

	public void sendMessages(String msg) {
		try {
			if (msg.equals("<ct>")) {

				if (groupChat == false) {
					groupChat = true;
					System.out.println("Changed to group chat: ");
				} else {
					System.out.println("This is the list of users currently connected to the server.");
					bufferedWriter.write("<li>");
					bufferedWriter.newLine();
					bufferedWriter.flush();
					Thread.sleep(2000);
					System.out.print("Enter the user you want to msg with: ");
					chatter = sc.nextLine();
					groupChat = false;
					System.out.println("The chat has been started with " + chatter);
					System.out.println("All the messages you send after this will be sent only to " + chatter);
					System.out.println("To return to group chat press <ct>");

				}
			}

			else if (msg.startsWith("<ft>")) {
				String filePath;
				ProcessBuilder builder = new ProcessBuilder("cmd.exe", "/c", "start", ".");
				Process process = builder.start();
				String[] details = msg.split(",");
				filePath = details[1];

				try {
					File file = new File(filePath);
					if (!file.exists()) {
						System.out.println("File not found!");
						return;
					}
					// Notify server of file transfer
					if (groupChat == false) {
						bufferedWriter.write("<ft>," + chatter + "," + file.getName() + "," + file.length());
						bufferedWriter.newLine();
						bufferedWriter.flush();
					} else {
						bufferedWriter.write("<ft>," + "<gt>" + "," + file.getName() + "," + file.length());
						bufferedWriter.newLine();
						bufferedWriter.flush();

					}

					FileInputStream fis = new FileInputStream(file);
					OutputStream os = socket.getOutputStream();
					byte[] buffer = new byte[4096];
					int count;
					while ((count = fis.read(buffer)) > 0) {
						os.write(buffer, 0, count);
					}
					os.flush();
					fis.close();
					System.out.println("File sent: " + file.getName());
				} catch (Exception e) {
					e.printStackTrace();
				}

			}

			else {
				System.out.println(msg);
				if (groupChat == false) {
					bufferedWriter.write("<ct>," + chatter + "," + username + "," + msg);
					bufferedWriter.newLine();
					bufferedWriter.flush();
				} else {
					bufferedWriter.write(username + " : " + msg);
					bufferedWriter.newLine();
					bufferedWriter.flush();

				}
			}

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
						String msg = bufferedReader.readLine();

						if (msg != null && msg.startsWith("[FILE]:")) {
							String[] parts = msg.split(":");
							String fileName = parts[1];
							long fileSize = Long.parseLong(parts[2]);
							String sender = parts[3];
							byte[] fileBytes = new byte[(int) fileSize];
							InputStream is = socket.getInputStream();
							int read, totalRead = 0;
							while (totalRead < fileSize
									&& (read = is.read(fileBytes, totalRead, (int) (fileSize - totalRead))) > 0) {
								totalRead += read;
							}
							FileOutputStream fos = new FileOutputStream("received_" + fileName);
							fos.write(fileBytes);
							fos.close();
							System.out.println(
									"File received and saved as: " + "received_" + fileName + " from " + sender);
							clientUI.displayMessage(
									"File received and saved as: " + "received_" + fileName + " from " + sender);
						} else {
							System.out.println(msg);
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
		// removeClientHandler();
		try {
			if (bufferedReader != null) {
				bufferedReader.close();
			}

			if (bufferedWriter != null) {
				bufferedWriter.close();
			}
			if (socket != null) {
				socket.close();
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

}
