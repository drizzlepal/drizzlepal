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

list_host_names_from_hosts_file() {
	local hosts_file="$1"
	local filter="$2"
	local hostname_pattern="${3:-*}"
	local host_names=()
	local seen=" "

	if [ -z "$hosts_file" ]; then
		echo "用法: list_host_names_from_hosts_file <hosts文件路径> [过滤关键字] [主机名pattern]" >&2
		return 1
	fi

	if [ ! -f "$hosts_file" ]; then
		echo "错误: 找不到文件 $hosts_file" >&2
		return 1
	fi

	while read -r ip rest; do
		if [ -n "$filter" ]; then
			case "$rest" in
			*"$filter"*) ;;
			*) continue ;;
			esac
		fi

		for hostname in $rest; do
			case "$hostname" in
			$hostname_pattern)
				if [[ "$seen" != *" $hostname "* ]]; then
					host_names+=("$hostname")
					seen="$seen$hostname "
				fi
				;;
			esac
		done
	done < <(grep -vE '^[[:space:]]*#|^[[:space:]]*$' "$hosts_file")

	echo "${host_names[@]}"
}

show_loaded_file() {
	local path="$1"
	echo "加载上下文文件${path}内容如下：$(cat "$path")"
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

hosts_to_compose() {
	hosts_file="$1"
	filter="$2"
	if [ -z "$hosts_file" ]; then
		echo "用法: hosts_to_compose <hosts文件路径> [过滤关键字]" >&2
		return 1
	fi
	if [ ! -f "$hosts_file" ]; then
		echo "错误: 找不到文件 $hosts_file" >&2
		return 1
	fi
	grep -vE '^[[:space:]]*#|^[[:space:]]*$' "$hosts_file" | while read -r ip rest; do
		if [ -n "$filter" ]; then
			case "$rest" in
			*"$filter"*) ;;
			*) continue ;;
			esac
		fi
		for hostname in $rest; do
			printf '    - "%s:%s"\n' "$hostname" "$ip"
		done
	done
}

get_ip_by_hostname() {
	hosts_file="$1"
	hostname="$2"

	if [ -z "$hosts_file" ] || [ -z "$hostname" ]; then
		echo "用法: get_ip_by_hostname <hosts文件路径> <域名>" >&2
		return 1
	fi

	if [ ! -f "$hosts_file" ]; then
		echo "错误: 找不到文件 $hosts_file" >&2
		return 1
	fi

	grep -vE '^[[:space:]]*#|^[[:space:]]*$' "$hosts_file" | while read -r ip rest; do
		for h in $rest; do
			if [ "$h" = "$hostname" ]; then
				echo "$ip"
				return 0
			fi
		done
	done
}

max_odd() {
	local n="$1"
	# 校验输入是否为合法整数（允许负号）
	if ! [[ "$n" =~ ^-?[0-9]+$ ]]; then
		echo "错误: 请输入一个合法的整数" >&2
		return 1
	fi
	if [ "$n" -eq 0 ]; then
		echo "错误: 0 范围内没有奇数" >&2
		return 1
	fi
	local max_odd_val
	if [ $((n % 2)) -ne 0 ]; then
		# n 本身是奇数
		max_odd_val=$n
	else
		if [ "$n" -gt 0 ]; then
			max_odd_val=$((n - 1))
		else
			max_odd_val=$((n + 1))
		fi
	fi
	echo "$max_odd_val"
	return 0
}
