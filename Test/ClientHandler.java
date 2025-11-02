import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Queue;
import java.util.LinkedList;

public class ClientHandler implements Runnable {

	private Socket socket;
	private static HashSet<ClientHandler> clientHandlers = new HashSet<>();

	private BufferedReader bufferedReader;
	private BufferedWriter bufferedWriter;
	private String ClientUserName;

	private static Queue<String> messageQueue = new LinkedList<>();

	public ClientHandler(Socket socket) {
		try {
			this.socket = socket;
			this.bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
			this.ClientUserName = bufferedReader.readLine().trim();
			clientHandlers.add(this);

			// Send all old messages to new user
			for (String msg : messageQueue) {
				bufferedWriter.write(msg);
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
		messageQueue.add(msg); // Add every message to queue
		for (ClientHandler clientHandler : clientHandlers) {
			if (clientHandler == this)
				continue;
			try {
				clientHandler.bufferedWriter.write(msg);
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

	@Override
	public void run() {
		while (!socket.isClosed()) {
			try {
				// NOTE: The messages from the client is received here.

				String msgFromClient = bufferedReader.readLine();
				// NOTE: This if condition provides a list of all the users connected to server

				if (msgFromClient == null) {
					closeEveryThing(socket, bufferedReader, bufferedWriter);
					break;
				}
				if (msgFromClient.equals("<li>")) {
					int index = 1;
					for (ClientHandler clientHandler : clientHandlers) {
						bufferedWriter.write(index++ + ". " + clientHandler.ClientUserName + "\n");
					}
					bufferedWriter.newLine();
					bufferedWriter.flush();
				}

				// NOTE: This is the condition which receives the file from the client and sends
				// it to other client.

				else if (msgFromClient != null && msgFromClient.startsWith("<ft>")) {
					String[] parts = msgFromClient.split(",");
					String chatType = parts[1];
					String fileName = parts[2];
					long fileSize = Long.parseLong(parts[3]);
					byte[] fileBytes = new byte[(int) fileSize];
					InputStream is = socket.getInputStream();
					int read, totalRead = 0;
					while (totalRead < fileSize
							&& (read = is.read(fileBytes, totalRead, (int) (fileSize - totalRead))) > 0) {
						totalRead += read;
					}
					if (chatType.equals("<gt>")) {
						// Send '[FILE]... metadata' message and file bytes to all clients except the
						// sender
						for (ClientHandler clientHandler : clientHandlers) {
							if (clientHandler != this) {
								BufferedWriter outWriter = clientHandler.bufferedWriter;
								outWriter.write("[FILE]:" + fileName + ":" + fileSize + ":" + username); // Metadata,
																											// not file
																											// content!
								outWriter.newLine();
								outWriter.flush();
								OutputStream os = clientHandler.socket.getOutputStream();
								os.write(fileBytes, 0, fileBytes.length); // Send file content
								os.flush();
							}
						}
						// NOTE: This is for sending files in private Chat
					} else {

						String receiver = parts[2];

						for (ClientHandler clientHandler : clientHandlers) {
							if (clientHandler.ClientUserName.equals(receiver)) {
								BufferedWriter outWriter = clientHandler.bufferedWriter;
								outWriter.write("[FILE]:" + fileName + ":" + fileSize); // Metadata, not file content!
								outWriter.newLine();
								outWriter.flush();
								OutputStream os = clientHandler.socket.getOutputStream();
								os.write(fileBytes, 0, fileBytes.length); // Send file content
								os.flush();
							}

						}
					}
				}

				// NOTE: This is the condition which handles one to one chat.
				else if (msgFromClient.startsWith("<ct>")) {
					String[] details = msgFromClient.split(",");
					for (ClientHandler clientHandler : clientHandlers) {
						if (clientHandler.ClientUserName.equals(details[1].trim())) {
							clientHandler.bufferedWriter
									.write(details[2] + " has messaged you privately => " + details[3]);
							clientHandler.bufferedWriter.newLine();
							clientHandler.bufferedWriter.flush();
						}

					}

					// NOTE: This is the condition which handles group chat.
				} else {
					broadCastMessage(msgFromClient); // Messages stored/broadcast
				}
			} catch (Exception e) {
				closeEveryThing(socket, bufferedReader, bufferedWriter);
				break;
			}
		}
	}
}
