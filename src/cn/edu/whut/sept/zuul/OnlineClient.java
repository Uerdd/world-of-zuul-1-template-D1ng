package cn.edu.whut.sept.zuul;

import java.io.BufferedReader;
import java.io.Console;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** 该类是多人游戏的终端客户端，负责登录和转发玩家输入。 */
final class OnlineClient {
    /** 该客户端入口仅通过静态方法使用。 */
    private OnlineClient() { }

    /**
     * 建立连接，并使用用户名和口令注册或登录。
     *
     * @param host 服务器主机名或 IP 地址
     * @param port 服务器监听的 TCP 端口
     * @param name 玩家账号名
     * @param register 为 {@code true} 时注册，否则登录已有账号
     * @param tls 是否使用 TLS 建立连接
     * @throws IOException 连接、身份验证或读写游戏消息失败
     */
    static void run(String host, int port, String name, boolean register, boolean tls) throws IOException {
        BufferedReader keyboard = new BufferedReader(new InputStreamReader(System.in));
        try (Socket socket = connect(host, port, tls);
                DataOutputStream output = new DataOutputStream(socket.getOutputStream());
                DataInputStream input = new DataInputStream(socket.getInputStream())) {
            Console console = System.console();
            char[] password;
            if (console == null) {
                System.out.print("Password: ");
                String line = keyboard.readLine();
                password = line == null ? null : line.toCharArray();
            } else {
                password = console.readPassword("Password: ");
            }
            if (password == null) {
                return;
            }
            try {
                output.writeUTF(register ? "register" : "login");
                output.writeUTF(name);
                output.writeUTF(new String(password));
                output.flush();
            } finally {
                Arrays.fill(password, '\0');
            }
            if (!input.readBoolean()) {
                throw new IOException(input.readUTF());
            }
            while (true) {
                boolean finished = input.readBoolean();
                int length = input.readInt();
                if (length < 0 || length > 1024 * 1024) {
                    throw new IOException("Invalid server response length");
                }
                byte[] message = new byte[length];
                input.readFully(message);
                System.out.print(new String(message, StandardCharsets.UTF_8));
                if (finished) {
                    return;
                }
                System.out.print("> ");
                System.out.flush();
                String line = keyboard.readLine();
                if (line == null) {
                    return;
                }
                output.writeUTF(line);
                output.flush();
            }
        }
    }

    /**
     * 建立客户端连接。远程连接要求 TLS 并验证服务器身份。
     *
     * @param host 服务器主机名或 IP 地址
     * @param port 服务器监听的 TCP 端口
     * @param tls 是否启用 TLS
     * @return 可用于收发游戏消息的已连接套接字
     * @throws IOException 连接模式不符合要求、无法连接或 TLS 握手失败
     */
    private static Socket connect(String host, int port, boolean tls) throws IOException {
        InetAddress address = InetAddress.getByName(host);
        if (!tls && !address.isLoopbackAddress()) {
            throw new IOException("Remote connections require --tls.");
        }
        Socket plain = new Socket();
        try {
            plain.connect(new InetSocketAddress(address, port), 8_000);
            plain.setSoTimeout(30_000);
            if (!tls) {
                return plain;
            }
            SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
            SSLSocket secure = (SSLSocket) factory.createSocket(plain, host, port, true);
            SSLParameters parameters = secure.getSSLParameters();
            parameters.setEndpointIdentificationAlgorithm("HTTPS");
            secure.setSSLParameters(parameters);
            secure.startHandshake();
            return secure;
        } catch (IOException | RuntimeException error) {
            plain.close();
            throw error;
        }
    }
}
