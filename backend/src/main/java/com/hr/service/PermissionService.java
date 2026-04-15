package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hr.entity.SysMenu;
import com.hr.entity.SysRoleMenu;
import com.hr.entity.SysUser;
import com.hr.mapper.SysMenuMapper;
import com.hr.mapper.SysRoleMenuMapper;
import com.hr.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class PermissionService {

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysMenuMapper menuMapper;

    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    /**
     * 获取用户权限标识列表
     */
    public Set<String> getUserPermissions(String username) {
        SysUser user = userMapper.selectByUsername(username);
        if (user == null || user.getRoleId() == null) {
            return Collections.emptySet();
        }
        
        // 管理员拥有所有权限
        if (user.getRoleId() == 1) {
            return Collections.singleton("*:*:*");
        }
        
        // 查询角色对应的菜单权限
        List<SysMenu> menus = menuMapper.selectByRoleId(user.getRoleId());
        return menus.stream()
                .map(SysMenu::getPerms)
                .filter(perms -> perms != null && !perms.isEmpty())
                .collect(Collectors.toSet());
    }

    /**
     * 获取用户菜单树
     */
    public List<SysMenu> getUserMenuTree(Long roleId) {
        List<SysMenu> menus;
        if (roleId != null && roleId == 1) {
            // 管理员获取所有菜单
            menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                    .eq(SysMenu::getVisible, 1)
                    .in(SysMenu::getMenuType, "M", "C")
                    .orderByAsc(SysMenu::getSort));
        } else {
            // 其他角色获取授权菜单
            menus = menuMapper.selectByRoleId(roleId);
            menus = menus.stream()
                    .filter(m -> m.getVisible() == 1)
                    .filter(m -> "M".equals(m.getMenuType()) || "C".equals(m.getMenuType()))
                    .collect(Collectors.toList());
        }
        return buildMenuTree(menus);
    }

    /**
     * 获取角色已授权的菜单ID列表
     */
    public List<Long> getRoleMenuIds(Long roleId) {
        return roleMenuMapper.selectMenuIdsByRoleId(roleId);
    }

    /**
     * 保存角色菜单权限
     */
    @Transactional
    public void saveRoleMenus(Long roleId, List<Long> menuIds) {
        // 先删除原有权限
        roleMenuMapper.deleteByRoleId(roleId);
        
        // 保存新权限
        if (menuIds != null && !menuIds.isEmpty()) {
            for (Long menuId : menuIds) {
                SysRoleMenu rm = new SysRoleMenu();
                rm.setRoleId(roleId);
                rm.setMenuId(menuId);
                roleMenuMapper.insert(rm);
            }
        }
    }

    /**
     * 构建菜单树
     */
    private List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        Map<Long, SysMenu> menuMap = menus.stream()
                .collect(Collectors.toMap(SysMenu::getId, m -> m));
        List<SysMenu> tree = new ArrayList<>();
        
        for (SysMenu menu : menus) {
            if (menu.getParentId() == 0) {
                tree.add(menu);
            } else {
                SysMenu parent = menuMap.get(menu.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) {
                        parent.setChildren(new ArrayList<>());
                    }
                    parent.getChildren().add(menu);
                }
            }
        }
        return tree;
    }

    /**
     * 获取所有菜单列表（用于权限分配）
     */
    public List<SysMenu> getAllMenuTree() {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getSort));
        return buildMenuTree(menus);
    }

    /**
     * 检查用户是否有权限
     */
    public boolean hasPermission(String username, String permission) {
        Set<String> permissions = getUserPermissions(username);
        if (permissions.contains("*:*:*")) {
            return true;
        }
        return permissions.contains(permission);
    }
}
