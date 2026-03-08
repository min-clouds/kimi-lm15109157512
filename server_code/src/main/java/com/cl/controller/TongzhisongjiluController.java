package com.cl.controller;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.util.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

import com.cl.utils.ValidatorUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.cl.annotation.IgnoreAuth;
import com.cl.annotation.SysLog;

import com.cl.entity.TongzhisongjiluEntity;
import com.cl.entity.view.TongzhisongjiluView;

import com.cl.service.TongzhisongjiluService;
import com.cl.service.TokenService;
import com.cl.utils.PageUtils;
import com.cl.utils.R;
import com.cl.utils.MPUtil;
import com.cl.utils.MapUtils;
import com.cl.utils.CommonUtil;
import com.cl.utils.NotificationUtil;

/**
 * 通知发送记录
 * 后端接口
 * @author 
 * @email 
 * @date 2025-03-08
 */
@RestController
@RequestMapping("/tongzhisongjilu")
public class TongzhisongjiluController {
    @Autowired
    private TongzhisongjiluService tongzhisongjiluService;

    @Autowired
    private NotificationUtil notificationUtil;


    


    /**
     * 后台列表
     * 仅管理员可访问
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,TongzhisongjiluEntity tongzhisongjilu,
            HttpServletRequest request){
        // 权限验证：仅管理员可访问
        String tableName = (String) request.getSession().getAttribute("tableName");
        if (!"users".equals(tableName)) {
            return R.error("无权限访问");
        }
        
        EntityWrapper<TongzhisongjiluEntity> ew = new EntityWrapper<TongzhisongjiluEntity>();
        
        PageUtils page = tongzhisongjiluService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, tongzhisongjilu), params), params));
        return R.ok().put("data", page);
    }
    
    /**
     * 前端列表（忽略，此功能仅管理员使用）
     */
	@IgnoreAuth
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params,TongzhisongjiluEntity tongzhisongjilu,
		HttpServletRequest request){
        return R.error("无权限访问");
    }

	/**
	 * 列表（忽略，此功能仅管理员使用）
	 */
    @RequestMapping("/lists")
    public R list( TongzhisongjiluEntity tongzhisongjilu, HttpServletRequest request){
        // 权限验证：仅管理员可访问
        String tableName = (String) request.getSession().getAttribute("tableName");
        if (!"users".equals(tableName)) {
            return R.error("无权限访问");
        }
        
       	EntityWrapper<TongzhisongjiluEntity> ew = new EntityWrapper<TongzhisongjiluEntity>();
      	ew.allEq(MPUtil.allEQMapPre( tongzhisongjilu, "tongzhisongjilu")); 
        return R.ok().put("data", tongzhisongjiluService.selectListView(ew));
    }

	 /**
     * 查询
     * 仅管理员可访问
     */
    @RequestMapping("/query")
    public R query(TongzhisongjiluEntity tongzhisongjilu, HttpServletRequest request){
        // 权限验证：仅管理员可访问
        String tableName = (String) request.getSession().getAttribute("tableName");
        if (!"users".equals(tableName)) {
            return R.error("无权限访问");
        }
        
        EntityWrapper< TongzhisongjiluEntity> ew = new EntityWrapper< TongzhisongjiluEntity>();
 		ew.allEq(MPUtil.allEQMapPre( tongzhisongjilu, "tongzhisongjilu")); 
		TongzhisongjiluView tongzhisongjiluView =  tongzhisongjiluService.selectView(ew);
		return R.ok("查询通知发送记录成功").put("data", tongzhisongjiluView);
    }
	
    /**
     * 后端详情
     * 仅管理员可访问
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        // 权限验证：仅管理员可访问
        String tableName = (String) request.getSession().getAttribute("tableName");
        if (!"users".equals(tableName)) {
            return R.error("无权限访问");
        }
        
        // 参数验证
        if (id == null || id <= 0) {
            return R.error("参数错误");
        }
        
        TongzhisongjiluEntity tongzhisongjilu = tongzhisongjiluService.selectById(id);
        if (tongzhisongjilu == null) {
            return R.error("记录不存在");
        }
        
		tongzhisongjilu = tongzhisongjiluService.selectView(new EntityWrapper<TongzhisongjiluEntity>().eq("id", id));
        return R.ok().put("data", tongzhisongjilu);
    }

    /**
     * 前端详情（忽略，此功能仅管理员使用）
     */
	@IgnoreAuth
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") Long id){
        return R.error("无权限访问");
    }
    



    /**
     * 后端保存（忽略，系统自动创建）
     */
    @RequestMapping("/save")
    @SysLog("新增通知发送记录")
    public R save(@RequestBody TongzhisongjiluEntity tongzhisongjilu, HttpServletRequest request){
        return R.error("不允许手动创建");
    }
    
    /**
     * 前端保存（忽略，系统自动创建）
     */
    @SysLog("新增通知发送记录")
    @RequestMapping("/add")
    public R add(@RequestBody TongzhisongjiluEntity tongzhisongjilu, HttpServletRequest request){
        return R.error("不允许手动创建");
    }


    /**
     * 修改
     * 仅管理员可修改备注
     */
    @RequestMapping("/update")
    @Transactional
    @SysLog("修改通知发送记录")
    public R update(@RequestBody TongzhisongjiluEntity tongzhisongjilu, HttpServletRequest request){
        // 权限验证：仅管理员可访问
        String tableName = (String) request.getSession().getAttribute("tableName");
        if (!"users".equals(tableName)) {
            return R.error("无权限访问");
        }
        
        // 参数验证
        if (tongzhisongjilu == null || tongzhisongjilu.getId() == null) {
            return R.error("参数错误");
        }
        
        // 只允许修改管理员备注
        TongzhisongjiluEntity existing = tongzhisongjiluService.selectById(tongzhisongjilu.getId());
        if (existing == null) {
            return R.error("记录不存在");
        }
        
        existing.setGuanliyuanbeizhu(tongzhisongjilu.getGuanliyuanbeizhu());
        tongzhisongjiluService.updateById(existing);
        return R.ok();
    }
    

    
    /**
     * 删除
     * 仅管理员可删除
     */
    @RequestMapping("/delete")
    @SysLog("删除通知发送记录")
    public R delete(@RequestBody Long[] ids, HttpServletRequest request){
        // 权限验证：仅管理员可访问
        String tableName = (String) request.getSession().getAttribute("tableName");
        if (!"users".equals(tableName)) {
            return R.error("无权限访问");
        }
        
        // 参数验证
        if (ids == null || ids.length == 0) {
            return R.error("参数错误");
        }
        
        tongzhisongjiluService.deleteBatchIds(Arrays.asList(ids));
        return R.ok();
    }
    
	/**
     * 手动重试通知发送
     * 仅管理员可操作
     */
    @RequestMapping("/retry/{id}")
    @Transactional
    @SysLog("手动重试通知发送")
    public R retry(@PathVariable("id") Long id, HttpServletRequest request){
        // 权限验证：仅管理员可访问
        String tableName = (String) request.getSession().getAttribute("tableName");
        if (!"users".equals(tableName)) {
            return R.error("无权限访问");
        }
        
        // 参数验证
        if (id == null || id <= 0) {
            return R.error("参数错误");
        }
        
        TongzhisongjiluEntity tongzhisongjilu = tongzhisongjiluService.selectById(id);
        if(tongzhisongjilu != null) {
            // 检查是否超过最大重试次数
            Integer currentRetry = tongzhisongjilu.getChongshicishu() == null ? 0 : tongzhisongjilu.getChongshicishu();
            Integer maxRetry = tongzhisongjilu.getMaxChongshicishu() == null ? 3 : tongzhisongjilu.getMaxChongshicishu();
            
            if (currentRetry >= maxRetry) {
                // 重置重试次数
                tongzhisongjilu.setChongshicishu(0);
            }
            
            tongzhisongjilu.setSongzhuangtai("待发送");
            tongzhisongjilu.setShibaiyuanyin(null);
            tongzhisongjiluService.updateById(tongzhisongjilu);
            
            // 异步发送
            notificationUtil.sendNotificationAsync(id);
        } else {
            return R.error("记录不存在");
        }
        return R.ok();
    }
	

}
