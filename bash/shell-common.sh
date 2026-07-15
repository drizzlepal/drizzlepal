#/bin/bash
# 提取字符串末尾的连续数字，并去除前导0
# 用法: extract_trailing_number "<字符串>"
# 成功: 通过 echo 输出十进制数字，返回码 0
# 失败(末尾无数字): 不输出，返回码 1
extract_trailing_number() {
	local input="$1"
	local match

	if [[ -z "$input" ]]; then
		echo "extract_trailing_number: 参数为空" >&2
		return 1
	fi

	if [[ "$input" =~ ([0-9]+)$ ]]; then
		match="${BASH_REMATCH[1]}"
		echo $((10#$match)) # 10# 强制十进制解析，自动去掉前导0，且不会误判为八进制
		return 0
	else
		echo "extract_trailing_number: 字符串末尾未找到数字 -> $input" >&2
		return 1
	fi
}

to_upper() {
	echo "$1" | tr '[:lower:]' '[:upper:]'
}

to_lower() {
	echo "$1" | tr '[:upper:]' '[:lower:]'
}

# 接收一个父路径目录，返回该目录下的所有子目录名称数组
list_child_dir_names() {
	local parent_dir="$1"
	local child_dir_names=()
	for child_dir in "$parent_dir"/*; do
		if [ -d "$child_dir" ]; then
			child_dir_names+=("$(basename "$child_dir")")
		fi
	done
	echo "${child_dir_names[@]}"
}

show_loaded_file() {
	local path="$1"
	echo "加载 $path
$(cat "$path")"
}

load_file() {
	local path="$1"
	source "$path"
}

load_path_env_file() {
	local path="$1"
	load_file "$path/.env"
	show_loaded_file "$path/.env"
	load_file "$path/.env.local"
	show_loaded_file "$path/.env.local"
}

confirm_message() {
	local message="$1"
	read -p "$message [Y/n, q/Q退出] " confirm
	if [ -z "$confirm" ] || [ "$confirm" = "Y" ] || [ "$confirm" = "y" ]; then
		return 0
	else
		if [ "$confirm" = "Q" ] || [ "$confirm" = "q" ]; then
			echo "已退出"
			exit 1
		fi
		if [ "$confirm" != "N" ] && [ "$confirm" != "n" ]; then
			echo "无效的输入: $confirm 请输入 Y/n"
			confirm_message "$message"
		fi
		return 1
	fi
}
