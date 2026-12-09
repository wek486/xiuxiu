package com.ruoyi.xiuxiu;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;

@Service
public class AmapAddressService
{
    private final String key;
    private final HttpClient client;

    public AmapAddressService(@Value("${XIUXIU_AMAP_WEB_KEY:}") String key,
        @Value("${xiuxiu.amap.proxy:${HTTPS_PROXY:}}") String proxy)
    {
        this.key = key.strip();
        HttpClient.Builder builder = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4));
        if (!proxy.isBlank())
        {
            URI uri = URI.create(proxy.strip());
            if (!"http".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null)
            {
                throw new IllegalArgumentException("高德代理必须是无身份信息的 HTTP 代理地址");
            }
            builder.proxy(ProxySelector.of(new InetSocketAddress(uri.getHost(), uri.getPort() < 0 ? 80 : uri.getPort())));
        }
        this.client = builder.build();
    }

    public boolean available()
    {
        return !key.isBlank();
    }

    public record Coordinates(BigDecimal longitude, BigDecimal latitude) {}

    public record Place(String address, BigDecimal longitude, BigDecimal latitude) {}

    public Place locate(Coordinates position)
    {
        if (!validCoordinates(position.longitude(), position.latitude()))
        {
            throw new ServiceException("定位坐标无效，请重新定位或手动填写地址");
        }
        if (!available())
        {
            throw new ServiceException("高德定位服务尚未配置，请手动填写地址");
        }

        // Browser geolocation returns WGS84. Amap reverse geocoding expects GCJ-02.
        String gps = position.longitude().setScale(6, RoundingMode.HALF_UP).toPlainString()
            + "," + position.latitude().setScale(6, RoundingMode.HALF_UP).toPlainString();
        JSONObject converted = request("/v3/assistant/coordinate/convert", "coordsys=gps&locations=" + encode(gps));
        String location = converted.getString("locations");
        String[] values = location == null ? new String[0] : location.split(",", -1);
        if (values.length != 2)
        {
            throw unavailable();
        }
        BigDecimal longitude;
        BigDecimal latitude;
        try
        {
            longitude = new BigDecimal(values[0]);
            latitude = new BigDecimal(values[1]);
        }
        catch (NumberFormatException e)
        {
            throw unavailable();
        }
        if (!validCoordinates(longitude, latitude))
        {
            throw unavailable();
        }

        String point = longitude.setScale(6, RoundingMode.HALF_UP).toPlainString() + ","
            + latitude.setScale(6, RoundingMode.HALF_UP).toPlainString();
        JSONObject result = request("/v3/geocode/regeo", "extensions=base&location=" + encode(point));
        JSONObject regeo = result.getJSONObject("regeocode");
        String address = regeo != null && regeo.get("formatted_address") instanceof String value ? value.strip() : "";
        if (address.isBlank())
        {
            throw new ServiceException("没有查到当前位置的详细地址，请手动填写");
        }
        return new Place(address, longitude, latitude);
    }

    private JSONObject request(String path, String query)
    {
        String url = "https://restapi.amap.com" + path + "?" + query + "&key=" + encode(key);
        try
        {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200)
            {
                throw unavailable();
            }
            JSONObject result = JSON.parseObject(response.body());
            if (result == null || !"1".equals(result.getString("status")))
            {
                throw unavailable();
            }
            return result;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw unavailable();
        }
        catch (IOException | JSONException e)
        {
            throw unavailable();
        }
    }

    static boolean validCoordinates(BigDecimal longitude, BigDecimal latitude)
    {
        return longitude != null && latitude != null
            && longitude.abs().compareTo(BigDecimal.valueOf(180)) <= 0
            && latitude.abs().compareTo(BigDecimal.valueOf(90)) <= 0;
    }

    private static String encode(String value)
    {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static ServiceException unavailable()
    {
        return new ServiceException("暂时无法解析当前位置，请重试或手动填写地址");
    }
}
