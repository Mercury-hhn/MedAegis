package com.itheima.utils;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.commons.mail.EmailAttachment;
import org.apache.commons.mail.HtmlEmail;
import org.apache.commons.mail.MultiPartEmail;
import org.apache.commons.mail.DefaultAuthenticator;

import java.io.File;

public class EmailUtil {

	private static final Log log = LogFactory.getLog(EmailUtil.class);

	private static final String MAIL_HOST = System.getenv("HEALTH_MAIL_HOST");
	private static final String MAIL_USERNAME = System.getenv("HEALTH_MAIL_USERNAME");
	private static final String MAIL_PASSWORD = System.getenv("HEALTH_MAIL_PASSWORD");
	private static final String MAIL_FROMNAME = "健康管理系统";
	private static final int MAIL_PORT = 587;//邮箱服务的端口号  587是QQ邮箱的端口号



	private static final String SSL_PROTOCOLS = "TLSv1.2";

	public static void sendHtmlEmail(String addr, String subject, String htmlMsg) {
		try {
			HtmlEmail email = new HtmlEmail();
			email.setHostName(MAIL_HOST); // 设定smtp服务器
			email.setSmtpPort(MAIL_PORT);
			email.setAuthenticator(new DefaultAuthenticator(MAIL_USERNAME, MAIL_PASSWORD)); // 设定smtp服务器的认证资料信息
			email.setStartTLSEnabled(true); // 启用TLS
			email.getMailSession().getProperties().put("mail.smtp.ssl.protocols", SSL_PROTOCOLS); // 强制使用特定的TLS版本

			email.addTo(addr, "receiver"); // 设定收件人
			email.setFrom(MAIL_USERNAME, MAIL_FROMNAME);
			email.setSubject(subject);
			email.setHtmlMsg(htmlMsg);
			email.setCharset("UTF-8");

			System.out.println("准备给[" + addr + "]发送邮件，主题[" + subject + "]内容[" + htmlMsg + "]");
			email.send();
			System.out.println("邮件发送成功，收件人: " + addr + ", 邮件内容: " + htmlMsg);
		} catch (Exception e) {
			log.error("发送邮件给: " + addr + "时出现了异常: " + e.getMessage());
			e.printStackTrace();
		}
	}

	public static void sendMultipartEmail(String[] addrs, String subject, String msg, String... filePath) {
		StringBuffer addressTo = new StringBuffer();
		try {
			MultiPartEmail email = new MultiPartEmail();
			email.setHostName(MAIL_HOST); // 设定smtp服务器
			email.setSmtpPort(MAIL_PORT);
			email.setAuthentication(MAIL_USERNAME, MAIL_PASSWORD); // 设定smtp服务器的认证资料信息
			if (addrs != null && addrs.length > 0) {
				for (String addr : addrs) {
					addressTo.append(addr + ", ");
					email.addTo(addr, "reciever"); // 设定收件人
				}
			}
			email.setFrom(MAIL_USERNAME, MAIL_FROMNAME);
			email.setSubject(subject);
			email.setMsg(msg);
			email.setCharset("utf-8");

			// 加入附件
			if (filePath != null && filePath.length > 0) {
				for (String path : filePath) {
					File f = new File(path);
					EmailAttachment attachment = new EmailAttachment();
					attachment.setPath(path);// 本地文件
					attachment.setDisposition(EmailAttachment.ATTACHMENT);
					attachment.setDescription(f.getName());
					attachment.setName(f.getName());
					email.attach(attachment);
				}
			}

			System.out.println("准备给[" + addressTo.toString() + "]发送邮件，主题[" + subject + "]内容[" + msg + "]");
			// 发送邮件
			email.send();
			log.info("邮件发送成功，收件人: " + addressTo.toString() + ", 邮件内容: " + msg);
		} catch (Exception e) {
			log.info("发送邮件给: " + addressTo.toString() + "时出现了异常: " + e.getMessage());
			e.printStackTrace();
		}
	}

	public static void sendMultipartEmail(Object[] addrs, String subject, String msg) {
		StringBuffer addressTo = new StringBuffer();
		try {
			MultiPartEmail email = new MultiPartEmail();
			email.setHostName(MAIL_HOST); // 设定smtp服务器
			email.setSmtpPort(MAIL_PORT);
			email.setAuthentication(MAIL_USERNAME, MAIL_PASSWORD); // 设定smtp服务器的认证资料信息
			if (addrs != null && addrs.length > 0) {
				for (Object addr : addrs) {
					addressTo.append(addr + ", ");
					email.addTo(String.valueOf(addr), "reciever"); // 设定收件人
				}
			}
			email.setFrom(MAIL_USERNAME, MAIL_FROMNAME);
			email.setSubject(subject);
			email.setMsg(msg);
			email.setCharset("utf-8");

			System.out.println("准备给[" + addressTo.toString() + "]发送邮件，主题[" + subject + "]内容[" + msg + "]");
			// 发送邮件
			email.send();
			log.info("邮件发送成功，收件人: " + addressTo.toString() + ", 邮件内容: " + msg);
		} catch (Exception e) {
			log.info("发送邮件给: " + addressTo.toString() + "时出现了异常: " + e.getMessage());
			e.printStackTrace();
		}
	}


}
