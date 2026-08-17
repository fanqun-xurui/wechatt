package com.example.wechat.exception;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;

@Data
@NoArgsConstructor
public class Resp<T> {
    private Integer code;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private T data;
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private String message;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Resp.Paging paging;

    public Resp(Integer code, T data, String message) {
        this.code = code;
        this.data = data;
        this.message = message;
    }

    public static <U> ResponseEntity<?> ok(U data) {
        Resp<U> resp = new Resp<U>(200, data, "请求成功");

        return ResponseEntity.ok(resp);
    }

    public static <U> ResponseEntity<?> ok(U data, String errorMsg) {
        Resp<U> resp = new Resp<U>(200, data, errorMsg);

        return ResponseEntity.ok(resp);
    }

    public static <U> ResponseEntity<?> ok(IPage<U> data) {
        Resp<List<U>> resp = new Resp<>(200, data.getRecords(), null);
        Resp.Paging paging = new Resp.Paging((int) data.getTotal(), (int) data.getCurrent(), (int) data.getSize());
        resp.setPaging(paging);
        return ResponseEntity.ok(resp);
    }

    public static <U> ResponseEntity<?> ok(U data, int total, int pageNum, int pageSize) {
        Resp<U> resp = new Resp<U>(200, data, null);
        Resp.Paging paging = new Resp.Paging(total, pageNum, pageSize);
        resp.setPaging(paging);

        return ResponseEntity.ok(resp);
    }

    public static ResponseEntity<?> ok() {
        return ok(new HashMap<String, String>());
    }

    public static ResponseEntity<?> fail(Integer code, String errorMsg) {
        Resp<Boolean> resp = new Resp<>(code, false, errorMsg);
        return ResponseEntity.ok(resp);
    }

    public static ResponseEntity<?> fail(String errorMsg) {
        return fail(400, errorMsg);
    }

    @Data
    public static class Paging {
        private int total;
        private int pageNum;
        private int pageSize;
        // 总记录数
        private long totalNum;

        public Paging(int total, int pageNum, int pageSize) {
            this.total = total;
            this.pageNum = pageNum;
            this.pageSize = pageSize;
        }

        public Paging(int total, int pageNum, int pageSize, long totalNum) {
            this.total = total;
            this.pageNum = pageNum;
            this.pageSize = pageSize;
            this.totalNum = totalNum;
        }
    }
}






