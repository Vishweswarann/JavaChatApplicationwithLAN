import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.awt.CardLayout;
import java.awt.*;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

public class ClientUI extends JFrame implements ActionListener {

	private JPanel groupchatPanel, privatechatPanel;

	private Client client;

	JTextField name;
	JLabel nameLabel, connectedUsersLabel;
	JButton btn1, btn2;
	private CardLayout cardLayout;
	private JPanel cardPanel;

	private JTextArea messageArea;
	private JTextField inputField;
	private JButton sendButton;

	private JButton openButton;
	private JFileChooser fileChooser;
	private File selectedFile;
	private JLabel fileLabel;
	private JButton sendFileButton;

	public ClientUI(Client client) {

		this.client = client;
		this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		this.setSize(500, 500);

		// Create CardLayout and main panel
		cardLayout = new CardLayout();
		cardPanel = new JPanel(cardLayout);

		/////////////////////////////////////////////////////////
		// NOTE: <---- This is for creating the groupchat panel --->
		/////////////////////////////////////////////////////////

		groupchatPanel = new JPanel();
		BoxLayout boxLayout = new BoxLayout(groupchatPanel, BoxLayout.Y_AXIS);

		groupchatPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

		// NOTE: THIS is for the name text field

		nameLabel = new JLabel("Name: ");
		nameLabel.setBorder(new EmptyBorder(0, 0, 10, 0));
		name = new JTextField();
		name.setText("User1");
		name.setMaximumSize(new Dimension(500, 30));
		name.setBorder(new EmptyBorder(0, 0, 10, 0));

		btn1 = new JButton("Private Chat");
		btn1.addActionListener(e -> cardLayout.show(cardPanel, "privatechatPanel"));
		groupchatPanel.add(btn1);

		// NOTE: This is for adding all the elements to the panel
		groupchatPanel.setLayout(boxLayout);
		// groupchatPanel.setBorder(10, 30, 0, 0);

		messageArea = new JTextArea();
		messageArea.setEditable(false); // Cannot edit
		messageArea.setLineWrap(true); // Wrap text
		messageArea.setWrapStyleWord(true); // Wrap by word
		messageArea.setFont(new Font("Arial", Font.PLAIN, 12));
		messageArea.setMargin(new Insets(10, 10, 10, 10)); // Padding

		// Add scroll pane to message area
		JScrollPane scrollPane = new JScrollPane(messageArea);
		scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);

		// Create input panel at bottom
		JPanel inputPanel = new JPanel(new BorderLayout());
		inputField = new JTextField();
		inputField.setMaximumSize(new Dimension(1000, 50));
		sendButton = new JButton("Send");

		// Button action
		sendButton.addActionListener(e -> sendMessage());
		inputField.addActionListener(e -> sendMessage()); // Enter key

		// NOTE: This is for creating the file chooser
		openButton = new JButton("Open a file");
		openButton.addActionListener(this);
		fileChooser = new JFileChooser();

		groupchatPanel.add(nameLabel);
		groupchatPanel.add(name);
		groupchatPanel.add(btn1);
		groupchatPanel.add(messageArea);
		groupchatPanel.add(inputField);
		groupchatPanel.add(sendButton);
		groupchatPanel.add(openButton);

		///////////////////////////////////////////////////////////////////////
		// NOTE: <------- This is for creating One to One chat panel --->
		///////////////////////////////////////////////////////////////////////

		privatechatPanel = new JPanel();
		BoxLayout boxLayout2 = new BoxLayout(privatechatPanel, BoxLayout.Y_AXIS);

		privatechatPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

		// NOTE: THIS is for the name text field

		nameLabel = new JLabel("Name: ");
		nameLabel.setBorder(new EmptyBorder(0, 0, 10, 0));
		name = new JTextField();
		name.setText("User1");
		name.setMaximumSize(new Dimension(500, 30));
		name.setBorder(new EmptyBorder(0, 0, 10, 0));

		// NOTE: This is for adding all the elements to the panel
		privatechatPanel.setLayout(boxLayout2);
		// privatechatPanel.setBorder(10, 30, 0, 0);

		privatechatPanel.add(nameLabel);
		privatechatPanel.add(name);

		cardPanel.add(groupchatPanel, "groupchatPanel");
		cardPanel.add(privatechatPanel, "privatechatPanel");

		this.add(cardPanel);
		this.setVisible(true);
	}

	@Override
	public void actionPerformed(ActionEvent a) {
		if (a.getSource() == openButton) {
			int returnVal = fileChooser.showOpenDialog(this);
			if (returnVal == JFileChooser.APPROVE_OPTION) {
				selectedFile = fileChooser.getSelectedFile();
				System.out.println(selectedFile.getAbsolutePath());

				fileLabel = new JLabel("Selected file: " + selectedFile.getAbsolutePath());
				groupchatPanel.add(fileLabel);

				sendFileButton = new JButton("Send File");
				sendFileButton.addActionListener(this);
				groupchatPanel.add(sendFileButton);

				groupchatPanel.revalidate();
				groupchatPanel.repaint();

			} else {
				System.out.println("No file seleceted");
			}
		}

		else if (a.getSource() == sendFileButton) {
			client.sendMessages("<ft>," + selectedFile.getAbsolutePath());

		}

	}

	public void sendMessage() {
		String message = inputField.getText();
		if (!message.isEmpty()) {
			// Display sent message
			messageArea.append("You: " + message + "\n");
			inputField.setText("");

			// Auto-scroll to bottom
			messageArea.setCaretPosition(messageArea.getDocument().getLength());

			client.sendMessages(message);
		}
	}

	public void displayMessage(String msg) {
		messageArea.append(msg + "\n");
		messageArea.setCaretPosition(messageArea.getDocument().getLength());
	}
}
