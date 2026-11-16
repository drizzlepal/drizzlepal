package com.drizzlepal.commons.geoip;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.lionsoul.ip2region.xdb.Searcher;
import org.lionsoul.ip2region.xdb.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.model.CountryResponse;

/**
 * 离线 IP 归属地解析器：国内走 ip2region（xdb），国外走 MaxMind GeoLite2（mmdb），全程零公网依赖。
 *
 * <p>
 * 数据文件随本模块打包于 {@code classpath:geoip}，首次使用解压到系统临时目录后按需内存化查询：
 * <ul>
 *   <li>ip2region_v4.xdb / ip2region_v6.xdb：国内省市区，命中中国 country 时直接采用；</li>
 *   <li>GeoLite2-Country.mmdb：非中国 IP 归属国家（供国外 IP 兜底）；</li>
 *   <li>内网/回环/链路本地地址不查库，直接 {@link GeoIpResult#unknown()}；</li>
 *   <li>任一库加载失败或查询异常均静默降级，不向上抛错。</li>
 * </ul>
 * </p>
 */
public final class GeoIpResolver {

    /** 日志。 */
    private static final Logger LOG = LoggerFactory.getLogger(GeoIpResolver.class);

    /** classpath 下国内库 v4 路径。 */
    private static final String XDB_V4 = "geoip/ip2region_v4.xdb";

    /** classpath 下国内库 v6 路径。 */
    private static final String XDB_V6 = "geoip/ip2region_v6.xdb";

    /** classpath 下国外库路径。 */
    private static final String MMDB = "geoip/Geolite2-Country.mmdb";

    /** ip2region v4 查询器（懒加载）。 */
    private static volatile Searcher searcherV4;

    /** ip2region v6 查询器（懒加载）。 */
    private static volatile Searcher searcherV6;

    /** GeoLite2 查询器（懒加载）。 */
    private static volatile DatabaseReader geoliteReader;

    /** 工具类，禁止实例化。 */
    private GeoIpResolver() {
    }

    /**
     * 解析 IP 归属地。
     *
     * @param clientIp 客户端 IP（IPv4/IPv6）
     * @return 归属地结果，未知或不可解析时 {@link GeoIpResult#unknown()}
     */
    public static GeoIpResult resolve(String clientIp) {
        if (clientIp == null || clientIp.isBlank() || !isPublicAddress(clientIp.trim())) {
            return GeoIpResult.unknown();
        }
        String ip = clientIp.trim();
        GeoIpResult byIp2region = resolveByIp2region(ip);
        if (byIp2region.getCountry() != null && isChina(byIp2region.getCountry())) {
            return byIp2region;
        }
        GeoIpResult byGeolite = resolveByGeoLite(ip);
        if (byGeolite.getCountry() != null) {
            return byGeolite;
        }
        return byIp2region.getCountry() != null ? byIp2region : GeoIpResult.unknown();
    }

    /** ip2region 命中中国时直接采用（国内省市区最精细）。 */
    private static boolean isChina(String country) {
        return country != null && (country.contains("中国") || country.startsWith("中国") || "CN".equalsIgnoreCase(country));
    }

    private static GeoIpResult resolveByIp2region(String ip) {
        Searcher searcher = ip.contains(":") ? searcherV6() : searcherV4();
        if (searcher == null) {
            return GeoIpResult.unknown();
        }
        try {
            String region = searcher.search(ip);
            if (region == null || region.isBlank()) {
                return GeoIpResult.unknown();
            }
            // ip2region region 格式：国家|省/州|市|ISP|国家码（如 中国|江苏省|南京市|0|CN）
            String[] parts = region.split("\\|");
            String country = valueOrNull(parts, 0);
            String province = valueOrNull(parts, 1);
            String city = valueOrNull(parts, 2);
            return new GeoIpResult(country, province, city);
        } catch (Exception ex) {
            LOG.debug("ip2region 查询失败，ip={}: {}", ip, ex.getMessage());
            return GeoIpResult.unknown();
        }
    }

    private static GeoIpResult resolveByGeoLite(String ip) {
        DatabaseReader reader = geoliteReader();
        if (reader == null) {
            return GeoIpResult.unknown();
        }
        try {
            CountryResponse response = reader.country(InetAddress.getByName(ip));
            String country = response.getCountry() == null ? null
                    : emptyToNull(response.getCountry().getName());
            return new GeoIpResult(country, null, null);
        } catch (Exception ex) {
            LOG.debug("GeoLite2 查询失败，ip={}: {}", ip, ex.getMessage());
            return GeoIpResult.unknown();
        }
    }

    private static String valueOrNull(String[] parts, int index) {
        if (parts == null || index >= parts.length) {
            return null;
        }
        return emptyToNull(parts[index]);
    }

    private static String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() || "0".equals(trimmed) ? null : trimmed;
    }

    /** 内网/回环/链路本地/组播地址不做解析。 */
    private static boolean isPublicAddress(String ip) {
        try {
            InetAddress address = InetAddress.getByName(ip);
            return !address.isAnyLocalAddress() && !address.isLoopbackAddress() && !address.isLinkLocalAddress()
                    && !address.isSiteLocalAddress() && !address.isMulticastAddress();
        } catch (Exception ex) {
            return false;
        }
    }

    private static Searcher searcherV4() {
        Searcher searcher = searcherV4;
        if (searcher == null) {
            synchronized (GeoIpResolver.class) {
                if (searcherV4 == null) {
                    searcherV4 = loadSearcher(Version.IPv4, XDB_V4);
                }
                searcher = searcherV4;
            }
        }
        return searcher;
    }

    private static Searcher searcherV6() {
        Searcher searcher = searcherV6;
        if (searcher == null) {
            synchronized (GeoIpResolver.class) {
                if (searcherV6 == null) {
                    searcherV6 = loadSearcher(Version.IPv6, XDB_V6);
                }
                searcher = searcherV6;
            }
        }
        return searcher;
    }

    private static Searcher loadSearcher(Version version, String classpath) {
        try {
            Searcher searcher = Searcher.newWithFileOnly(version, toTempFile(classpath).getPath());
            LOG.info("ip2region {} 离线库加载成功", version.name);
            return searcher;
        } catch (Exception ex) {
            LOG.warn("ip2region {} 离线库加载失败：{}", version.name, ex.getMessage());
            return null;
        }
    }

    private static DatabaseReader geoliteReader() {
        DatabaseReader reader = geoliteReader;
        if (reader == null) {
            synchronized (GeoIpResolver.class) {
                if (geoliteReader == null) {
                    try {
                        geoliteReader = new DatabaseReader.Builder(toTempFile(MMDB)).build();
                        LOG.info("GeoLite2 离线库加载成功");
                    } catch (Exception ex) {
                        LOG.warn("GeoLite2 离线库加载失败：{}", ex.getMessage());
                        geoliteReader = null;
                    }
                }
                reader = geoliteReader;
            }
        }
        return reader;
    }

    /** classpath 资源解压到临时目录并返回文件（供需要 File 的库使用），进程退出时自动清理。 */
    private static File toTempFile(String classpath) throws IOException {
        Path tmp = Files.createTempFile("drizzlepal-geoip-", Path.of(classpath).getFileName().toString());
        try (InputStream in = GeoIpResolver.class.getClassLoader().getResourceAsStream(classpath)) {
            if (in == null) {
                throw new IOException("classpath 资源不存在: " + classpath);
            }
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
        }
        tmp.toFile().deleteOnExit();
        return tmp.toFile();
    }
}
