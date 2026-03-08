package com.cl.controller;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.util.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

import com.cl.utils.ValidatorUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

import com.cl.entity.TongzhijiluEntity;
import com.cl.entity.view.TongzhijiluView;

import com.cl.service.TongzhijiluService;
import com.cl.service.TokenService;
import com.cl.utils.PageUtils;
import com.cl.utils.R;
import com.cl.utils.MPUtil;
import com.cl.utils.MapUtils;
import com.cl.utils.CommonUtil;

/**
 * 通知记录
 * 后端接口
 * 
 * @author 
 * @email 
 * @date 2025-03-27 15:44:15
 */
@RestController
@RequestMapping("/tongzhijilu")
public class TongzhijiluController {
    
    private static final Logger logger = LoggerFactory.getLogger(TongzhijiluController.class);
    
    @Autowired
    private TongzhijiluService tongzhijiluService;

    /**
     * 后台列表
     * 权限：管理员
     * 
     * @param params 查询参数
     * @param tongzhijilu 查询条件
     * @param request HTTP请求
     * @return 分页数据
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params, TongzhijiluEntity tongzhijilu,
                  HttpServletRequest request) {
        // 权限检查：只有管理员可以访问后台列表
        String tableName = request.getSession().getAttribute("tableName").toString();
        if (!"users".equals(tableName)) {
            return R.error(403, "无权访问");
        }
        
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<TongzhijiluEntity>();
        PageUtils page = tongzhijiluService.queryPage(params, 
                MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, tongzhijilu), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 前端列表
     * 权限：公开
     * 
     * @param params 查询参数
     * @param tongzhijilu 查询条件
     * @param request HTTP请求
     * @return 分页数据
     */
    @IgnoreAuth
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params, TongzhijiluEntity tongzhijilu,
                  HttpServletRequest request) {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<TongzhijiluEntity>();
        PageUtils page = tongzhijiluService.queryPage(params, 
                MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, tongzhijilu), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 列表查询
     * 
     * @param tongzhijilu 查询条件
     * @return 列表数据
     */
    @RequestMapping("/lists")
    public R list(TongzhijiluEntity tongzhijilu) {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<TongzhijiluEntity>();
        ew.allEq(MPUtil.allEQMapPre(tongzhijilu, "tongzhijilu"));
        return R.ok().put("data", tongzhijiluService.selectListView(ew));
    }

    /**
     * 查询单条记录
     * 
     * @param tongzhijilu 查询条件
     * @return 单条记录
     */
    @RequestMapping("/query")
    public R query(TongzhijiluEntity tongzhijilu) {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<TongzhijiluEntity>();
        ew.allEq(MPUtil.allEQMapPre(tongzhijilu, "tongzhijilu"));
        TongzhijiluView tongzhijiluView = tongzhijiluService.selectView(ew);
        return R.ok("查询通知记录成功").put("data", tongzhijiluView);
    }

    /**
     * 后端详情
     * 权限：管理员或记录所属用户
     * 
     * @param id 记录ID
     * @param request HTTP请求
     * @return 详情数据
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request) {
        String tableName = request.getSession().getAttribute("tableName").toString();
        String username = (String) request.getSession().getAttribute("username");
        
        TongzhijiluEntity tongzhijilu = tongzhijiluService.selectById(id);
        if (tongzhijilu == null) {
            return R.error("记录不存在");
        }
        
        // 权限检查：管理员或记录所属用户可以查看
        if (!"users".equals(tableName) && !username.equals(tongzhijilu.getZhanghao())) {
            return R.error(403, "无权访问");
        }
        
        tongzhijilu = tongzhijiluService.selectView(new EntityWrapper<TongzhijiluEntity>().eq("id", id));
        return R.ok().put("data", tongzhijilu);
    }

    /**
     * 前端详情
     * 权限：公开
     * 
     * @param id 记录ID
     * @return 详情数据
     */
    @IgnoreAuth
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") Long id) {
        TongzhijiluEntity tongzhijilu = tongzhijiluService.selectById(id);
        tongzhijilu = tongzhijiluService.selectView(new EntityWrapper<TongzhijiluEntity>().eq("id", id));
        return R.ok().put("data", tongzhijilu);
    }

    /**
     * 后端保存
     * 权限：管理员
     * 
     * @param tongzhijilu 通知记录
     * @param request HTTP请求
     * @return 操作结果
     */
    @RequestMapping("/save")
    @SysLog("新增通知记录")
    public R save(@RequestBody TongzhijiluEntity tongzhijilu, HttpServletRequest request) {
        // 权限检查：只有管理员可以新增
        String tableName = request.getSession().getAttribute("tableName").toString();
        if (!"users".equals(tableName)) {
            return R.error(403, "无权操作");
        }
        
        tongzhijilu.setAddtime(new Date());
        tongzhijiluService.insert(tongzhijilu);
        logger.info("管理员新增通知记录: id={}", tongzhijilu.getId());
        return R.ok();
    }

    /**
     * 前端保存
     * 权限：公开
     * 
     * @param tongzhijilu 通知记录
     * @param request HTTP请求
     * @return 操作结果
     */
    @SysLog("新增通知记录")
    @RequestMapping("/add")
    public R add(@RequestBody TongzhijiluEntity tongzhijilu, HttpServletRequest request) {
        tongzhijilu.setAddtime(new Date());
        tongzhijiluService.insert(tongzhijilu);
        return R.ok();
    }

    /**
     * 修改
     * 权限：管理员
     * 
     * @param tongzhijilu 通知记录
     * @param request HTTP请求
     * @return 操作结果
     */
    @RequestMapping("/update")
    @Transactional
    @SysLog("修改通知记录")
    public R update(@RequestBody TongzhijiluEntity tongzhijilu, HttpServletRequest request) {
        // 权限检查：只有管理员可以修改
        String tableName = request.getSession().getAttribute("tableName").toString();
        if (!"users".equals(tableName)) {
            return R.error(403, "无权操作");
        }
        
        tongzhijiluService.updateById(tongzhijilu);
        logger.info("管理员修改通知记录: id={}", tongzhijilu.getId());
        return R.ok();
    }

    /**
     * 删除
     * 权限：管理员
     * 
     * @param ids 记录ID数组
     * @param request HTTP请求
     * @return 操作结果
     */
    @RequestMapping("/delete")
    @SysLog("删除通知记录")
    public R delete(@RequestBody Long[] ids, HttpServletRequest request) {
        // 权限检查：只有管理员可以删除
        String tableName = request.getSession().getAttribute("tableName").toString();
        if (!"users".equals(tableName)) {
            return R.error(403, "无权操作");
        }
        
        tongzhijiluService.deleteBatchIds(Arrays.asList(ids));
        logger.info("管理员删除通知记录: ids={}", Arrays.toString(ids));
        return R.ok();
    }

    /**
     * 标记为已读
     * 权限：记录所属用户
     * 
     * @param id 记录ID
     * @param request HTTP请求
     * @return 操作结果
     */
    @RequestMapping("/markRead/{id}")
    @Transactional
    @SysLog("标记通知已读")
    public R markRead(@PathVariable("id") Long id, HttpServletRequest request) {
        String tableName = request.getSession().getAttribute("tableName").toString();
        String username = (String) request.getSession().getAttribute("username");
        
        TongzhijiluEntity tongzhijilu = tongzhijiluService.selectById(id);
        if (tongzhijilu == null) {
            return R.error("记录不存在");
        }
        
        // 权限检查：管理员或记录所属用户可以标记已读
        if (!"users".equals(tableName) && !username.equals(tongzhijilu.getZhanghao())) {
            return R.error(403, "无权操作");
        }
        
        tongzhijilu.setJieshouzhuangtai("2");
        tongzhijilu.setJieshoushijian(new Date());
        tongzhijiluService.updateById(tongzhijilu);
        logger.info("标记通知已读: id={}, user={}", id, username);
        return R.ok();
    }

    /**
     * 重试发送失败的通知
     * 权限：管理员
     * 
     * @param id 记录ID
     * @param request HTTP请求
     * @return 操作结果
     */
    @RequestMapping("/retry/{id}")
    @Transactional
    @SysLog("重试发送通知")
    public R retry(@PathVariable("id") Long id, HttpServletRequest request) {
        // 权限检查：只有管理员可以重试
        String tableName = request.getSession().getAttribute("tableName").toString();
        if (!"users".equals(tableName)) {
            return R.error(403, "无权操作，仅管理员可重试发送");
        }
        
        TongzhijiluEntity tongzhijilu = tongzhijiluService.selectById(id);
        if (tongzhijilu == null) {
            return R.error("通知记录不存在");
        }
        if (!"2".equals(tongzhijilu.getFasongzhuangtai())) {
            return R.error("只有发送失败的通知才能重试");
        }

        tongzhijilu.setFasongzhuangtai("0");
        tongzhijilu.setChongshicishu(tongzhijilu.getChongshicishu() + 1);
        tongzhijilu.setShibaiyuanyin(null);
        tongzhijiluService.updateById(tongzhijilu);
        
        logger.info("管理员重试发送通知: id={}", id);
        return R.ok("已加入重试队列");
    }

    /**
     * 批量重试
     * 权限：管理员
     * 
     * @param ids 记录ID数组
     * @param request HTTP请求
     * @return 操作结果
     */
    @RequestMapping("/retryBatch")
    @Transactional
    @SysLog("批量重试通知")
    public R retryBatch(@RequestBody Long[] ids, HttpServletRequest request) {
        // 权限检查：只有管理员可以批量重试
        String tableName = request.getSession().getAttribute("tableName").toString();
        if (!"users".equals(tableName)) {
            return R.error(403, "无权操作，仅管理员可批量重试");
        }
        
        int successCount = 0;
        for (Long id : ids) {
            TongzhijiluEntity tongzhijilu = tongzhijiluService.selectById(id);
            if (tongzhijilu != null && "2".equals(tongzhijilu.getFasongzhuangtai())) {
                tongzhijilu.setFasongzhuangtai("0");
                tongzhijilu.setChongshicishu(tongzhijilu.getChongshicishu() + 1);
                tongzhijilu.setShibaiyuanyin(null);
                tongzhijiluService.updateById(tongzhijilu);
                successCount++;
            }
        }
        
        logger.info("管理员批量重试通知: ids={}, successCount={}", Arrays.toString(ids), successCount);
        return R.ok("批量重试成功，共重试 " + successCount + " 条记录");
    }

    /**
     * 获取用户的通知列表
     * 权限：当前登录用户
     * 
     * @param params 查询参数
     * @param request HTTP请求
     * @return 分页数据
     */
    @RequestMapping("/myList")
    public R myList(@RequestParam Map<String, Object> params, HttpServletRequest request) {
        String tableName = request.getSession().getAttribute("tableName").toString();
        String username = (String) request.getSession().getAttribute("username");

        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<TongzhijiluEntity>();
        if (tableName.equals("yonghu")) {
            ew.eq("zhanghao", username);
        }
        ew.orderBy("addtime", false);

        PageUtils page = tongzhijiluService.queryPage(params, ew);
        return R.ok().put("data", page);
    }

    /**
     * 获取未读通知数量
     * 权限：当前登录用户
     * 
     * @param request HTTP请求
     * @return 未读数量
     */
    @RequestMapping("/unreadCount")
    public R unreadCount(HttpServletRequest request) {
        String tableName = request.getSession().getAttribute("tableName").toString();
        String username = (String) request.getSession().getAttribute("username");

        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<TongzhijiluEntity>();
        if (tableName.equals("yonghu")) {
            ew.eq("zhanghao", username);
        }
        ew.eq("jieshouzhuangtai", "0");

        int count = tongzhijiluService.selectCount(ew);
        return R.ok().put("count", count);
    }

    /**
     * 获取发送统计
     * 权限：管理员
     * 
     * @param request HTTP请求
     * @return 统计数据
     */
    @RequestMapping("/statistics")
    public R statistics(HttpServletRequest request) {
        // 权限检查：只有管理员可以查看统计
        String tableName = request.getSession().getAttribute("tableName").toString();
        if (!"users".equals(tableName)) {
            return R.error(403, "无权访问");
        }
        
        Map<String, Object> result = new HashMap<>();

        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<TongzhijiluEntity>();
        ew.eq("fasongzhuangtai", "1");
        int successCount = tongzhijiluService.selectCount(ew);
        result.put("successCount", successCount);

        ew = new EntityWrapper<TongzhijiluEntity>();
        ew.eq("fasongzhuangtai", "2");
        int failCount = tongzhijiluService.selectCount(ew);
        result.put("failCount", failCount);

        ew = new EntityWrapper<TongzhijiluEntity>();
        ew.eq("fasongzhuangtai", "0");
        int pendingCount = tongzhijiluService.selectCount(ew);
        result.put("pendingCount", pendingCount);

        logger.info("管理员查询发送统计: successCount={}, failCount={}, pendingCount={}", 
                successCount, failCount, pendingCount);
        return R.ok().put("data", result);
    }

}
