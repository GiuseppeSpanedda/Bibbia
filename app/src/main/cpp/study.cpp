#include <jni.h>
#include "llama.h"
#include <algorithm>
#include <atomic>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

// The Java executor serializes requests. Cancellation never touches a freed context.
static std::atomic<jlong> cancelled{0};
static std::once_flag initialized;
static bool abort_generation(void *key) {
    return cancelled.load() == *static_cast<jlong *>(key);
}
extern "C" JNIEXPORT void JNICALL
Java_it_giuseppe_bibbia_LocalAI_cancel(JNIEnv *, jclass, jlong id) {
    cancelled.store(id);
}

extern "C" JNIEXPORT jint JNICALL
Java_it_giuseppe_bibbia_LocalAI_generate(JNIEnv *env, jobject receiver, jlong id,
                                         jstring path, jbyteArray input, jint threads, jint limit) {
    try {
        std::call_once(initialized, [] {
            llama_log_set([](ggml_log_level, const char *, void *) {}, nullptr);
            llama_backend_init();
        });
        auto method = env->GetMethodID(env->GetObjectClass(receiver), "emit", "([B)V");
        auto progress = env->GetMethodID(env->GetObjectClass(receiver), "progress", "(I)V");
        if (!method || !progress) return -1;
        auto params = llama_model_default_params();
        params.n_gpu_layers = 0;
        params.use_mmap = true;
        params.progress_callback_user_data = &id;
        params.progress_callback = [](float, void *key) {return !abort_generation(key);};
        const char *name = env->GetStringUTFChars(path, nullptr);
        if (!name) return -1;
        std::string file(name);
        env->ReleaseStringUTFChars(path,name);
        using Model = std::unique_ptr<llama_model, decltype(&llama_model_free)>;
        Model model(llama_model_load_from_file(file.c_str(),params), llama_model_free);
        if (!model || abort_generation(&id)) return -1;
        const auto *vocab = llama_model_get_vocab(model.get());
        auto cp = llama_context_default_params();
        cp.n_ctx = 1536;
        cp.n_batch = cp.n_ubatch = 96;
        cp.n_threads = cp.n_threads_batch = threads;
        std::string text(env->GetArrayLength(input), '\0');
        env->GetByteArrayRegion(input, 0, text.size(), reinterpret_cast<jbyte *>(text.data()));
        std::vector<llama_token> tokens(cp.n_ctx);
        int count = llama_tokenize(vocab,text.data(),text.size(),tokens.data(),tokens.size(),false,true);
        if (count < 1 || count + limit > cp.n_ctx) return -2;

        using Context = std::unique_ptr<llama_context, decltype(&llama_free)>;
        Context ctx(llama_init_from_model(model.get(),cp), llama_free);
        if (!ctx) return -1;
        llama_set_abort_callback(ctx.get(),abort_generation,&id);
        for (int i=0; i<count; i+=cp.n_batch) {
            env->CallVoidMethod(receiver,progress,static_cast<jint>(i*100/count));
            if (env->ExceptionCheck()) return -1;
            if (abort_generation(&id) || llama_decode(ctx.get(),llama_batch_get_one(
                    tokens.data()+i,std::min<int>(cp.n_batch,count-i))) != 0) return -1;
        }
        using Sampler = std::unique_ptr<llama_sampler, decltype(&llama_sampler_free)>;
        Sampler chain(llama_sampler_chain_init(llama_sampler_chain_default_params()),llama_sampler_free);
        llama_sampler_chain_add(chain.get(),llama_sampler_init_penalties(64,1.10f,0.0f,0.0f));
        llama_sampler_chain_add(chain.get(),llama_sampler_init_top_k(20));
        llama_sampler_chain_add(chain.get(),llama_sampler_init_top_p(.85f,1));
        llama_sampler_chain_add(chain.get(),llama_sampler_init_temp(.32f));
        llama_sampler_chain_add(chain.get(),llama_sampler_init_dist(42));
        for (int i=0; i<limit; ++i) {
            if (abort_generation(&id)) return -1;
            auto next=llama_sampler_sample(chain.get(),ctx.get(),-1);
            if (llama_vocab_is_eog(vocab,next)) return i;
            char piece[1024];
            int len=llama_token_to_piece(vocab,next,piece,sizeof(piece),0,false);
            if (len < 0) return -1;
            jbyteArray bytes=env->NewByteArray(len);
            if (!bytes) return -1;
            env->SetByteArrayRegion(bytes,0,len,reinterpret_cast<jbyte *>(piece));
            env->CallVoidMethod(receiver,method,bytes);
            env->DeleteLocalRef(bytes);
            if (env->ExceptionCheck()) return -1;
            if (i+1<limit && llama_decode(ctx.get(),llama_batch_get_one(&next,1)) != 0) return -1;
        }
        return limit;
    } catch (...) {
        return -1;
    }
}
