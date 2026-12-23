package com.healthboot.controller;


import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Address;
import com.healthboot.service.AddressService;
import com.healthboot.utils.GetImagesPathUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/address")
public class AddressController {

    @Reference
    private AddressService addressService;

    @RequestMapping("upload")
    public Result upload(@RequestParam("imgFile") MultipartFile imgFile) {
        String originalFilename = imgFile.getOriginalFilename();
        int index = originalFilename.lastIndexOf(".");
        String pn = originalFilename.substring(index - 1);
        String fileName = UUID.randomUUID().toString() + pn;
        String staticPath = GetImagesPathUtils.getPath();
        String imgPath = staticPath + fileName;
        try {
            imgFile.transferTo(new File(imgPath));
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.PIC_UPLOAD_FAIL);
        }
        return new Result(true, MessageConstant.PIC_UPLOAD_SUCCESS, fileName);
    }

    //分页查询所有机构信息
    @RequestMapping("/findPage")
    public PageResult findPage(@RequestBody QueryPageBean queryPageBean) {

        return addressService.findPage(queryPageBean);
    }

    //查询所有体检机构信息
    @RequestMapping("/findAll")
    public Result findAll() {
        try {
            List<Address> addressList = addressService.findAll();
            return new Result(true, MessageConstant.QUERY_ADDRESS_LIST_SUCCESS, addressList);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.QUERY_ADDRESS_LIST_FAIL);
        }
    }


    //兼容旧页面调用
    @RequestMapping("/findAllAddress")
    public Result findAllAddress() {
        return findAll();
    }

    //添加体检机构功能
    @RequestMapping("/add")
    public Result add(@RequestBody Address address) {
        try {
            addressService.add(address);
            return new Result(true, MessageConstant.ADD_ADDRESS_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.ADD_ADDRESS_FAIL);
        }
    }

    //删除体检机构功能
    @RequestMapping("/delete")
    public Result delete(Integer id) {
        try {
            //判断中间关联表   t_order_address  中是否存在该机构编号的引用
            long num = addressService.findByAddressId(id);
            if (num > 0) {
                return new Result(false, MessageConstant.DELETE_ADDRESS_AND_FAIL);
            } else {
                addressService.delete(id);
                return new Result(true, MessageConstant.DELETE_ADDRESS_SUCCESS);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.DELETE_ADDRESS_FAIL);
        }
    }


    //根据机构id查询信息进行回显
    @RequestMapping("/findUpdate")
    public Result findUpdate(Integer id) {
        try {
            Address address = addressService.findUpdate(id);
            return new Result(true, MessageConstant.GET_ADDRESS_SUCCESS, address);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_ADDRESS_FAIL);
        }
    }


    //修改机构功能
    @RequestMapping("/edit")
    public Result edit(@RequestBody Address address) {
        try {
            addressService.edit(address);
            return new Result(true, MessageConstant.EDIT_ADDRESS_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.EDIT_ADDRESS_FAIL);
        }
    }
}

