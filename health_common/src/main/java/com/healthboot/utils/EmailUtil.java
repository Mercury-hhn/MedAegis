package com.healthboot.utils;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.commons.mail.EmailAttachment;
import org.apache.commons.mail.HtmlEmail;
import org.apache.commons.mail.MultiPartEmail;
import org.apache.commons.mail.DefaultAuthenticator;

import java.io.File;

public class EmailUtil {

	private static final Log log = LogFactory.getLog(EmailUtil.class);

	private static final String ENV_MAIL_HOST = "HEALTH_MAIL_HOST";
	private static final String ENV_MAIL_USERNAME = "HEALTH_MAIL_USERNAME";
	private static final String ENV_MAIL_PASSWORD = "HEALTH_MAIL_PASSWORD";
	private static final String ENV_MAIL_FROMNAME = "HEALTH_MAIL_FROMNAME";
	private static final String ENV_MAIL_PORT = "HEALTH_MAIL_PORT";
	private static final String ENV_MAIL_SSL_PROTOCOLS = "HEALTH_MAIL_SSL_PROTOCOLS";

	private static final int DEFAULT_MAIL_PORT = 587;
	private static final String DEFAULT_FROMNAME = "体检预约与报告管理系统";
	private static final String DEFAULT_SSL_PROTOCOLS = "TLSv1.2";

	public static void sendHtmlEmail(String addr, String subject, String htmlMsg) {
		try {
			String host = requireEnv(ENV_MAIL_HOST, "邮件SMTP地址");
			String username = requireEnv(ENV_MAIL_USERNAME, "发件邮箱账号");
			String password = requireEnv(ENV_MAIL_PASSWORD, "发件邮箱密码/授权码");
			String fromName = envOrDefault(ENV_MAIL_FROMNAME, DEFAULT_FROMNAME);
			int port = parsePort(System.getenv(ENV_MAIL_PORT), DEFAULT_MAIL_PORT);
			String sslProtocols = envOrDefault(ENV_MAIL_SSL_PROTOCOLS, DEFAULT_SSL_PROTOCOLS);

			HtmlEmail email = new HtmlEmail();
			email.setHostName(host); // 设定smtp服务器
			email.setSmtpPort(port);
			email.setAuthenticator(new DefaultAuthenticator(username, password)); // 设定smtp服务器的认证资料信息
			email.setStartTLSEnabled(true); // 启用TLS
			email.getMailSession().getProperties().put("mail.smtp.ssl.protocols", sslProtocols); // 强制使用特定的TLS版本

			email.addTo(addr, "receiver"); // 设定收件人
			email.setFrom(username, fromName);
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

	private static int parsePort(String value, int defaultPort) {
		if (value == null) {
			return defaultPort;
		}
		String v = value.trim();
		if (v.isEmpty()) {
			return defaultPort;
		}
		try {
			return Integer.parseInt(v);
		} catch (Exception ignored) {
			return defaultPort;
		}
	}

	private static String envOrDefault(String key, String defaultValue) {
		String value = System.getenv(key);
		if (value == null) {
			return defaultValue;
		}
		String v = value.trim();
		return v.isEmpty() ? defaultValue : v;
	}

	private static String requireEnv(String key, String name) {
		String value = System.getenv(key);
		if (value == null) {
			throw new IllegalStateException(name + "未配置：请设置环境变量 " + key);
		}
		String v = value.trim();
		if (v.isEmpty()) {
			throw new IllegalStateException(name + "未配置：请设置环境变量 " + key);
		}
		return v;
	}

	public static void sendMultipartEmail(String[] addrs, String subject, String msg, String... filePath) {
		StringBuffer addressTo = new StringBuffer();
		try {
			String host = requireEnv(ENV_MAIL_HOST, "邮件SMTP地址");
			String username = requireEnv(ENV_MAIL_USERNAME, "发件邮箱账号");
			String password = requireEnv(ENV_MAIL_PASSWORD, "发件邮箱密码/授权码");
			String fromName = envOrDefault(ENV_MAIL_FROMNAME, DEFAULT_FROMNAME);
			int port = parsePort(System.getenv(ENV_MAIL_PORT), DEFAULT_MAIL_PORT);
			String sslProtocols = envOrDefault(ENV_MAIL_SSL_PROTOCOLS, DEFAULT_SSL_PROTOCOLS);

			MultiPartEmail email = new MultiPartEmail();
			email.setHostName(host); // 设定smtp服务器
			email.setSmtpPort(port);
			email.setAuthenticator(new DefaultAuthenticator(username, password)); // 设定smtp服务器的认证资料信息
			email.setStartTLSEnabled(true);
			email.getMailSession().getProperties().put("mail.smtp.ssl.protocols", sslProtocols);
			if (addrs != null && addrs.length > 0) {
				for (String addr : addrs) {
					addressTo.append(addr + ", ");
					email.addTo(addr, "reciever"); // 设定收件人
				}
			}
			email.setFrom(username, fromName);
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
			String host = requireEnv(ENV_MAIL_HOST, "邮件SMTP地址");
			String username = requireEnv(ENV_MAIL_USERNAME, "发件邮箱账号");
			String password = requireEnv(ENV_MAIL_PASSWORD, "发件邮箱密码/授权码");
			String fromName = envOrDefault(ENV_MAIL_FROMNAME, DEFAULT_FROMNAME);
			int port = parsePort(System.getenv(ENV_MAIL_PORT), DEFAULT_MAIL_PORT);
			String sslProtocols = envOrDefault(ENV_MAIL_SSL_PROTOCOLS, DEFAULT_SSL_PROTOCOLS);

			MultiPartEmail email = new MultiPartEmail();
			email.setHostName(host); // 设定smtp服务器
			email.setSmtpPort(port);
			email.setAuthenticator(new DefaultAuthenticator(username, password)); // 设定smtp服务器的认证资料信息
			email.setStartTLSEnabled(true);
			email.getMailSession().getProperties().put("mail.smtp.ssl.protocols", sslProtocols);
			if (addrs != null && addrs.length > 0) {
				for (Object addr : addrs) {
					addressTo.append(addr + ", ");
					email.addTo(String.valueOf(addr), "reciever"); // 设定收件人
				}
			}
			email.setFrom(username, fromName);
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

