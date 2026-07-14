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
