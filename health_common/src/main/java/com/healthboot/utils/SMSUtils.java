package com.healthboot.utils;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.dysmsapi.model.v20170525.SendSmsRequest;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import com.aliyuncs.profile.IClientProfile;

import java.util.Date;

/**
 * 短信发送工具类
 */
public class SMSUtils {
	public static final String VALIDATE_CODE = "SMS_203670009";//发送短信验证码
	public static final String ORDER_NOTICE = "SMS_203660028";//体检预约成功通知

	private static final String ENV_ACCESS_KEY_ID = "HEALTH_ALIYUN_ACCESS_KEY_ID";
	private static final String ENV_ACCESS_KEY_SECRET = "HEALTH_ALIYUN_ACCESS_KEY_SECRET";
	private static final String ENV_SMS_SIGN_NAME = "HEALTH_ALIYUN_SMS_SIGN_NAME";
	private static final String ENV_SMS_REGION = "HEALTH_ALIYUN_SMS_REGION";
	private static final String DEFAULT_REGION = "cn-hangzhou";
	private static final String DEFAULT_SIGN_NAME = "体检预约与报告管理系统";

	/**
	 * 发送短信
	 * @param phoneNumbers
	 * @param param
	 * @throws ClientException
	 */
	public static void sendShortMessage(String templateCode,String phoneNumbers,String param) throws ClientException{
		sendShortMessageJson(templateCode, phoneNumbers,
				"{\"code\":\"" + escapeJson(param == null ? "" : param) + "\"}");
	}

	public static void sendShortMessageJson(String templateCode, String phoneNumbers, String templateParamJson) throws ClientException {
		// 设置超时时间-可自行调整
		System.setProperty("sun.net.client.defaultConnectTimeout", "10000");
		System.setProperty("sun.net.client.defaultReadTimeout", "10000");
		// 初始化ascClient需要的几个参数
		final String product = "Dysmsapi";// 短信API产品名称（短信产品名固定，无需修改）
		final String domain = "dysmsapi.aliyuncs.com";// 短信API产品域名（接口地址固定，无需修改）
		String accessKeyId = System.getenv(ENV_ACCESS_KEY_ID);
		String accessKeySecret = System.getenv(ENV_ACCESS_KEY_SECRET);
		if (isBlank(accessKeyId) || isBlank(accessKeySecret)) {
			throw new IllegalStateException("短信未配置：请设置 " + ENV_ACCESS_KEY_ID + "/" + ENV_ACCESS_KEY_SECRET);
		}
		String region = System.getenv(ENV_SMS_REGION);
		if (isBlank(region)) {
			region = DEFAULT_REGION;
		}
		String signName = System.getenv(ENV_SMS_SIGN_NAME);
		if (isBlank(signName)) {
			signName = DEFAULT_SIGN_NAME;
		}
		String paramJson = templateParamJson == null ? "{}" : templateParamJson.trim();
		if (paramJson.isEmpty()) {
			paramJson = "{}";
		}
		// 初始化ascClient,暂时不支持多region（请勿修改）
		IClientProfile profile = DefaultProfile.getProfile(region, accessKeyId, accessKeySecret);
		DefaultProfile.addEndpoint(region, region, product, domain);
		IAcsClient acsClient = new DefaultAcsClient(profile);
		// 组装请求对象
		SendSmsRequest request = new SendSmsRequest();
		// 使用post提交
		request.setMethod(MethodType.POST);
		request.setPhoneNumbers(phoneNumbers);
		request.setSignName(signName);
		request.setTemplateCode(templateCode);
		request.setTemplateParam(paramJson);
		acsClient.getAcsResponse(request);
	}
	public static void sendShortMessage2(String templateCode, String phoneNumbers, Date param) throws ClientException{
		sendShortMessage(templateCode, phoneNumbers, param == null ? "" : String.valueOf(param));
	}

	private static boolean isBlank(String s) {
		return s == null || s.trim().isEmpty();
	}

	private static String escapeJson(String text) {
		if (text == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(text.length() + 16);
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			switch (c) {
				case '"':
					sb.append("\\\"");
					break;
				case '\\':
					sb.append("\\\\");
					break;
				case '\n':
					sb.append("\\n");
					break;
				case '\r':
					sb.append("\\r");
					break;
				case '\t':
					sb.append("\\t");
					break;
				default:
					sb.append(c);
			}
		}
		return sb.toString();
	}
}

