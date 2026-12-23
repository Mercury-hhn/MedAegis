package com.healthboot.utils;

import com.google.gson.Gson;
import com.qiniu.common.QiniuException;
import com.qiniu.common.Zone;
import com.qiniu.http.Response;
import com.qiniu.storage.BucketManager;
import com.qiniu.storage.Configuration;
import com.qiniu.storage.UploadManager;
import com.qiniu.storage.model.DefaultPutRet;
import com.qiniu.util.Auth;

/**
 * 七牛云工具类
 */
public class QiniuUtils {
    private static final String ENV_ACCESS_KEY = "HEALTH_QINIU_ACCESS_KEY";
    private static final String ENV_SECRET_KEY = "HEALTH_QINIU_SECRET_KEY";
    private static final String ENV_BUCKET = "HEALTH_QINIU_BUCKET";

    public static void upload2Qiniu(String filePath,String fileName){
        //构造一个带指定Zone对象的配置类
        Configuration cfg = new Configuration(Zone.zone2());
        UploadManager uploadManager = new UploadManager(cfg);
        Auth auth = auth();
        String upToken = auth.uploadToken(bucket());
        try {
            Response response = uploadManager.put(filePath, fileName, upToken);
            //解析上传成功的结果
            DefaultPutRet putRet = new Gson().fromJson(response.bodyString(), DefaultPutRet.class);
        } catch (QiniuException ex) {
            Response r = ex.response;
            try {
                System.err.println(r.bodyString());
            } catch (QiniuException ex2) {
                //ignore
            }
        }
    }

    //上传文件
    public static void upload2Qiniu(byte[] bytes, String fileName){
        //构造一个带指定Zone对象的配置类
        Configuration cfg = new Configuration(Zone.zone2());
        //...其他参数参考类注释
        UploadManager uploadManager = new UploadManager(cfg);

        //默认不指定key的情况下，以文件内容的hash值作为文件名
        String key = fileName;
        Auth auth = auth();
        String upToken = auth.uploadToken(bucket());
        try {
            Response response = uploadManager.put(bytes, key, upToken);
            //解析上传成功的结果
            DefaultPutRet putRet = new Gson().fromJson(response.bodyString(), DefaultPutRet.class);
            System.out.println(putRet.key);
            System.out.println(putRet.hash);
        } catch (QiniuException ex) {
            Response r = ex.response;
            System.err.println(r.toString());
            try {
                System.err.println(r.bodyString());
            } catch (QiniuException ex2) {
                //ignore
            }
        }
    }

    //删除文件
    public static void deleteFileFromQiniu(String fileName){
        //构造一个带指定Zone对象的配置类
        Configuration cfg = new Configuration(Zone.zone2());
        String key = fileName;
        Auth auth = auth();
        BucketManager bucketManager = new BucketManager(auth, cfg);
        try {
            bucketManager.delete(bucket(), key);
        } catch (QiniuException ex) {
            //如果遇到异常，说明删除失败
            System.err.println(ex.code());
            System.err.println(ex.response.toString());
        }
    }

    private static String bucket() {
        return requireEnv(ENV_BUCKET, "七牛云 bucket");
    }

    private static Auth auth() {
        String ak = requireEnv(ENV_ACCESS_KEY, "七牛云 accessKey");
        String sk = requireEnv(ENV_SECRET_KEY, "七牛云 secretKey");
        return Auth.create(ak, sk);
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
}
