global_defs {
    router_id dev-pg18-ha
}

vrrp_instance VI_PG {
    state BACKUP
      interface ${KEEPALIVED_IFACE}
    virtual_router_id 51
    priority 100
    nopreempt
    advert_int 1
    virtual_ipaddress {
        ${POSTGRES18_HA_VIRTUAL_IP}
    }
}
