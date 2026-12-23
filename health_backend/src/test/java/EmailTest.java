import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.Properties;

public class EmailTest {

    public static void main(String[] args) {
        // 邮件发送者的邮箱地址和授权码请通过环境变量配置，严禁硬编码入库
        final String yourEmail = System.getenv("HEALTH_MAIL_USERNAME");
        final String yourPassword = System.getenv("HEALTH_MAIL_PASSWORD");

        // 收件人邮箱地址
        String recipientEmail = System.getenv("HEALTH_MAIL_TEST_TO");

        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.qq.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        // 强制使用特定的TLS版本
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");

        // 获取Session对象
        Session session = Session.getInstance(props, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(yourEmail, yourPassword);
            }
        });

        try {
            // 创建默认的MimeMessage对象
            MimeMessage message = new MimeMessage(session);

            // 设置发件人
            message.setFrom(new InternetAddress(yourEmail));

            // 设置收件人
            message.addRecipient(Message.RecipientType.TO, new InternetAddress(recipientEmail));

            // 设置邮件主题
            message.setSubject("Hello from JavaMail!");

            // 设置邮件内容
            message.setText("This is a test email sent from a JavaMail application.");

            // 发送消息
            Transport.send(message);

            System.out.println("Sent message successfully....");
        } catch (MessagingException mex) {
            mex.printStackTrace();
        }
    }
}