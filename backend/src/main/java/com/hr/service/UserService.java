package com.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hr.entity.SysMenu;
import com.hr.entity.SysUser;
import com.hr.mapper.SysMenuMapper;
import com.hr.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.hr.entity.SysDept;
import com.hr.entity.SysRole;
import com.hr.mapper.SysDeptMapper;
import com.hr.mapper.SysRoleMapper;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserService extends ServiceImpl<SysUserMapper, SysUser> implements UserDetailsService {

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysMenuMapper menuMapper;
    
    @Autowired
    private SysDeptMapper deptMapper;
    
    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new DisabledException("账号已被禁用，请联系管理员");
        }
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        if (user.getRoleId() != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRoleId()));
        }
        return new User(user.getUsername(), user.getPassword(), authorities);
    }

    public SysUser getByUsername(String username) {
        SysUser user = userMapper.selectByUsername(username);
        if (user != null) {
            if (user.getDeptId() != null) {
                SysDept dept = deptMapper.selectById(user.getDeptId());
                if (dept != null) user.setDeptName(dept.getDeptName());
            }
            if (user.getRoleId() != null) {
                SysRole role = roleMapper.selectById(user.getRoleId());
                if (role != null) user.setRoleName(role.getRoleName());
            }
        }
        return user;
    }

    /**
     * 获取用于权限查询的用户ID（优先使用OA用户ID）
     */
    public Long getPermissionUserId(SysUser user) {
        if (user == null) return null;
        return user.getOaUserId() != null ? user.getOaUserId() : user.getId();
    }

    /**
     * 获取用于权限查询的部门ID（优先使用OA部门ID，因为权限授予时使用的是OA部门ID）
     */
    public Long getPermissionDeptId(SysUser user) {
        if (user == null) return null;
        return user.getOaDeptId() != null ? user.getOaDeptId() : user.getDeptId();
    }
    
    /**
     * 验证用户密码
     */
    public boolean checkPassword(String username, String rawPassword) {
        SysUser user = userMapper.selectByUsername(username);
        if (user == null || user.getPassword() == null) {
            return false;
        }
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }

    public IPage<SysUser> getPage(Page<SysUser> page, String username, Long deptId) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (username != null && !username.isEmpty()) {
            wrapper.like(SysUser::getUsername, username)
                   .or().like(SysUser::getRealName, username);
        }
        if (deptId != null) {
            wrapper.eq(SysUser::getDeptId, deptId);
        }
        wrapper.orderByDesc(SysUser::getCreateTime);
        IPage<SysUser> result = page(page, wrapper);
        
        // 填充部门和角色名称
        Map<Long, String> deptNameMap = new HashMap<>();
        Map<Long, String> roleNameMap = new HashMap<>();
        for (SysUser user : result.getRecords()) {
            if (user.getDeptId() != null) {
                String deptName = deptNameMap.computeIfAbsent(user.getDeptId(), id -> {
                    SysDept dept = deptMapper.selectById(id);
                    return dept != null ? dept.getDeptName() : null;
                });
                user.setDeptName(deptName);
            }
            if (user.getRoleId() != null) {
                String roleName = roleNameMap.computeIfAbsent(user.getRoleId(), id -> {
                    SysRole role = roleMapper.selectById(id);
                    return role != null ? role.getRoleName() : null;
                });
                user.setRoleName(roleName);
            }
        }
        return result;
    }

    public boolean createUser(SysUser user) {
        // 根据deptName查找或创建部门
        if (user.getDeptId() == null && user.getDeptName() != null && !user.getDeptName().isEmpty()) {
            SysDept dept = deptMapper.selectOne(
                new LambdaQueryWrapper<SysDept>().eq(SysDept::getDeptName, user.getDeptName())
            );
            if (dept == null) {
                dept = new SysDept();
                dept.setDeptName(user.getDeptName());
                dept.setParentId(0L);
                dept.setSort(0);
                deptMapper.insert(dept);
            }
            user.setDeptId(dept.getId());
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return save(user);
    }

    public boolean updateUser(SysUser user) {
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            user.setPassword(null);
        }
        return updateById(user);
    }

    public List<SysMenu> getUserMenus(Long roleId) {
        List<SysMenu> menus;
        if (roleId != null && roleId == 1) {
            menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                    .eq(SysMenu::getVisible, 1)
                    .orderByAsc(SysMenu::getSort));
        } else {
            menus = menuMapper.selectByRoleId(roleId);
        }
        return buildMenuTree(menus);
    }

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
}
