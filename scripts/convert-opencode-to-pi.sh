#!/bin/bash
# 将 opencode skills 转换为 pi/feynman skills 格式

set -e

PROJECT_ROOT="/home/songyu/data/organization/drizzlepal"
PI_SKILLS_DIR="$PROJECT_ROOT/.pi/agent/skills"

# 创建目标目录
mkdir -p "$PI_SKILLS_DIR"

echo "🔄 开始转换 opencode skills 到 pi/feynman 格式..."

# backend skills
echo "📦 转换 backend skills..."
for skill_dir in "$PROJECT_ROOT/backend/.opencode/skills"/*/; do
    skill_name=$(basename "$skill_dir")
    skill_file="$skill_dir/SKILL.md"
    
    if [ -f "$skill_file" ]; then
        target_dir="$PI_SKILLS_DIR/backend-$skill_name"
        mkdir -p "$target_dir"
        
        # 复制 SKILL.md 并调整路径引用
        sed \
            -e 's|\.opencode/skills|pi/agent/skills|g' \
            -e 's|backend/.opencode|backend/.pi|g' \
            "$skill_file" > "$target_dir/SKILL.md"
        
        # 复制 references 目录（如果存在）
        if [ -d "$skill_dir/references" ]; then
            cp -r "$skill_dir/references" "$target_dir/"
        fi
        
        echo "  ✅ $skill_name"
    fi
done

# frontend skills
echo "🎨 转换 frontend skills..."
for skill_dir in "$PROJECT_ROOT/frontend/.opencode/skills"/*/; do
    skill_name=$(basename "$skill_dir")
    skill_file="$skill_dir/SKILL.md"
    
    if [ -f "$skill_file" ]; then
        target_dir="$PI_SKILLS_DIR/frontend-$skill_name"
        mkdir -p "$target_dir"
        
        # 复制 SKILL.md 并调整路径引用
        sed \
            -e 's|\.opencode/skills|pi/agent/skills|g' \
            -e 's|frontend/.opencode|frontend/.pi|g' \
            "$skill_file" > "$target_dir/SKILL.md"
        
        # 复制 references 目录（如果存在）
        if [ -d "$skill_dir/references" ]; then
            cp -r "$skill_dir/references" "$target_dir/"
        fi
        
        # 复制 templates 目录（如果存在）
        if [ -d "$skill_dir/templates" ]; then
            cp -r "$skill_dir/templates" "$target_dir/"
        fi
        
        echo "  ✅ $skill_name"
    fi
done

# infrastructure skills
echo "🔧 转换 infrastructure skills..."
for skill_dir in "$PROJECT_ROOT/infrastructure/.opencode/skills"/*/; do
    skill_name=$(basename "$skill_dir")
    skill_file="$skill_dir/SKILL.md"
    
    if [ -f "$skill_file" ]; then
        target_dir="$PI_SKILLS_DIR/infra-$skill_name"
        mkdir -p "$target_dir"
        
        # 复制 SKILL.md 并调整路径引用
        sed \
            -e 's|\.opencode/skills|pi/agent/skills|g' \
            -e 's|infrastructure/.opencode|infrastructure/.pi|g' \
            "$skill_file" > "$target_dir/SKILL.md"
        
        # 复制 references 目录（如果存在）
        if [ -d "$skill_dir/references" ]; then
            cp -r "$skill_dir/references" "$target_dir/"
        fi
        
        echo "  ✅ $skill_name"
    fi
done

echo ""
echo "✅ 转换完成！Skills 已保存到: $PI_SKILLS_DIR"
echo ""
echo "📋 已转换的 skills:"
ls -1 "$PI_SKILLS_DIR"
